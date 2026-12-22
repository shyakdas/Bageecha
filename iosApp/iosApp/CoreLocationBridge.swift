import CoreLocation
import Foundation
import Shared
import UIKit

/// The phone's rough location for Today's weather. Asks for "While using the app" permission (the
/// Info.plist keeps it approximate), reads one fix and names the town with CLGeocoder. Fixes cross
/// to Kotlin as small JSON strings.
final class CoreLocationBridge: NSObject, LocationBridge, CLLocationManagerDelegate {
    private let manager = CLLocationManager()
    private let geocoder = CLGeocoder()
    private var listeners: [UUID: (String) -> Void] = [:]
    private var waiting: [(String?) -> Void] = []

    override init() {
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyKilometer
    }

    func authorization() -> String {
        switch manager.authorizationStatus {
        case .authorizedWhenInUse, .authorizedAlways:
            return "granted"
        case .notDetermined:
            return "not_asked"
        default:
            return "denied"
        }
    }

    func listenAuthorization(onChange: @escaping (String) -> Void) -> BridgeListener {
        let id = UUID()
        listeners[id] = onChange
        onChange(authorization())
        return RemovableListener { [weak self] in self?.listeners[id] = nil }
    }

    func requestPermission() {
        manager.requestWhenInUseAuthorization()
    }

    func locate(onDone: @escaping (String?) -> Void) {
        guard authorization() == "granted" else { return onDone(nil) }
        waiting.append(onDone)
        if waiting.count == 1 { manager.requestLocation() }
    }

    func openSettings() {
        guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
        UIApplication.shared.open(url)
    }

    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        let status = authorization()
        listeners.values.forEach { $0(status) }
    }

    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let fix = locations.last else { return finish(with: nil) }
        geocoder.reverseGeocodeLocation(fix) { [weak self] marks, _ in
            self?.finish(with: Self.fixJson(fix, mark: marks?.first))
        }
    }

    func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        finish(with: nil)
    }

    private func finish(with result: String?) {
        let callbacks = waiting
        waiting = []
        callbacks.forEach { $0(result) }
    }

    /// {"latitude", "longitude", "name", "region"}; the name is empty when the town is unknown.
    private static func fixJson(_ fix: CLLocation, mark: CLPlacemark?) -> String? {
        let name = mark?.locality ?? mark?.subAdministrativeArea ?? mark?.administrativeArea ?? ""
        var region: [String] = []
        for part in [mark?.administrativeArea, mark?.country].compactMap({ $0 })
        where part != name && !region.contains(part) {
            region.append(part)
        }
        var fields: [String: Any] = [
            "latitude": fix.coordinate.latitude,
            "longitude": fix.coordinate.longitude,
            "name": name,
        ]
        if !region.isEmpty { fields["region"] = region.joined(separator: ", ") }
        guard let data = try? JSONSerialization.data(withJSONObject: fields) else { return nil }
        return String(data: data, encoding: .utf8)
    }
}
