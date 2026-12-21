import FirebaseAuth
import FirebaseCore
import FirebaseFirestore
import Foundation
import GoogleSignIn
import Shared
import UIKit

/// Firebase Authentication for the shared app. Owners cross to Kotlin as small JSON strings.
final class FirebaseAuthBridge: NSObject, AuthBridge {
    private var isSetUp: Bool { FirebaseApp.app() != nil }

    func currentUser() -> String? {
        guard isSetUp else { return nil }
        return Self.ownerJson(Auth.auth().currentUser)
    }

    func listen(onChange: @escaping (String?) -> Void) -> BridgeListener {
        guard isSetUp else {
            onChange(nil)
            return RemovableListener {}
        }
        let handle = Auth.auth().addStateDidChangeListener { _, user in
            onChange(Self.ownerJson(user))
        }
        return RemovableListener { Auth.auth().removeStateDidChangeListener(handle) }
    }

    func sendCode(phoneNumber: String, onDone: @escaping (String?, String?) -> Void) {
        guard isSetUp else { return onDone(nil, "not_set_up") }
        PhoneAuthProvider.provider().verifyPhoneNumber(phoneNumber, uiDelegate: nil) { id, error in
            if let error {
                onDone(nil, Self.problem(error))
            } else {
                onDone(id, nil)
            }
        }
    }

    func verifyCode(verificationId: String, code: String, onDone: @escaping (String?) -> Void) {
        guard isSetUp else { return onDone("not_set_up") }
        let credential = PhoneAuthProvider.provider().credential(
            withVerificationID: verificationId,
            verificationCode: code
        )
        Auth.auth().signIn(with: credential) { _, error in
            onDone(error.map(Self.problem))
        }
    }

    func signInWithGoogle(onDone: @escaping (String?) -> Void) {
        guard isSetUp, let clientId = FirebaseApp.app()?.options.clientID else {
            return onDone("not_set_up")
        }
        guard let presenter = Self.topViewController() else { return onDone("other") }
        GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientId)
        GIDSignIn.sharedInstance.signIn(withPresenting: presenter) { result, error in
            if let error {
                let cancelled = (error as NSError).code == GIDSignInError.Code.canceled.rawValue
                return onDone(cancelled ? "cancelled" : "other")
            }
            guard let user = result?.user, let idToken = user.idToken?.tokenString else {
                return onDone("other")
            }
            let credential = GoogleAuthProvider.credential(
                withIDToken: idToken,
                accessToken: user.accessToken.tokenString
            )
            Auth.auth().signIn(with: credential) { _, error in
                onDone(error.map(Self.problem))
            }
        }
    }

    func signOut() {
        guard isSetUp else { return }
        GIDSignIn.sharedInstance.signOut()
        try? Auth.auth().signOut()
    }

    private static func ownerJson(_ user: User?) -> String? {
        guard let user else { return nil }
        let isGoogle = user.providerData.contains { $0.providerID == "google.com" }
        let owner: [String: Any] = [
            "uid": user.uid,
            "name": user.displayName ?? "",
            "method": isGoogle ? "google" : "phone",
        ]
        guard let data = try? JSONSerialization.data(withJSONObject: owner) else { return nil }
        return String(data: data, encoding: .utf8)
    }

    private static func problem(_ error: Error) -> String {
        switch AuthErrorCode(rawValue: (error as NSError).code) {
        case .invalidVerificationCode, .sessionExpired: return "wrong_code"
        case .tooManyRequests, .quotaExceeded: return "too_many"
        case .operationNotAllowed, .appNotAuthorized, .invalidAPIKey: return "not_set_up"
        case .webContextCancelled: return "cancelled"
        default: return "other"
        }
    }

    private static func topViewController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive }
        var top = scene?.windows.first { $0.isKeyWindow }?.rootViewController
        while let presented = top?.presentedViewController { top = presented }
        return top
    }
}

/// Cloud Firestore for the shared app. Firestore keeps its copy on the phone, so listeners answer
/// offline and writes wait there until the phone is back online.
final class FirestoreBridgeImpl: NSObject, FirestoreBridge {
    private var db: Firestore? { FirebaseApp.app() == nil ? nil : Firestore.firestore() }

    func listenCollection(path: String, onChange: @escaping (String?, String?) -> Void) -> BridgeListener {
        guard let db else {
            onChange(nil, "not_set_up")
            return RemovableListener {}
        }
        let registration = db.collection(path).addSnapshotListener { snapshot, error in
            if let error { return onChange(nil, error.localizedDescription) }
            guard let snapshot else { return }
            let documents = snapshot.documents.map { Self.stored(id: $0.documentID, data: $0.data()) }
            onChange(Self.json(documents), nil)
        }
        return RemovableListener { registration.remove() }
    }

    func listenDocument(path: String, onChange: @escaping (String?, String?) -> Void) -> BridgeListener {
        guard let db else {
            onChange(nil, "not_set_up")
            return RemovableListener {}
        }
        let registration = db.document(path).addSnapshotListener { snapshot, error in
            if let error { return onChange(nil, error.localizedDescription) }
            guard let snapshot, snapshot.exists, let data = snapshot.data() else {
                return onChange(nil, nil)
            }
            onChange(Self.json(Self.stored(id: snapshot.documentID, data: data)), nil)
        }
        return RemovableListener { registration.remove() }
    }

    func mergeDocument(path: String, json: String, onFailed: @escaping (String) -> Void) {
        guard let db else { return onFailed("not_set_up") }
        guard
            let data = json.data(using: .utf8),
            let fields = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any]
        else { return onFailed("bad_data") }
        db.document(path).setData(fields, merge: true) { error in
            if let error { onFailed(error.localizedDescription) }
        }
        BackgroundSync.schedule()
    }

    func deleteDocument(path: String, onFailed: @escaping (String) -> Void) {
        guard let db else { return onFailed("not_set_up") }
        db.document(path).delete { error in
            if let error { onFailed(error.localizedDescription) }
        }
        BackgroundSync.schedule()
    }

    func makeId() -> String {
        db?.collection("ids").document().documentID ?? UUID().uuidString
    }

    private static func stored(id: String, data: [String: Any]) -> [String: Any] {
        ["id": id, "fields": plain(data)]
    }

    /// Firestore values as plain JSON values; times become epoch milliseconds, as on Android.
    private static func plain(_ value: Any) -> Any {
        switch value {
        case let timestamp as Timestamp: return Int64(timestamp.dateValue().timeIntervalSince1970 * 1000)
        case let map as [String: Any]: return map.mapValues(plain)
        case let list as [Any]: return list.map(plain)
        case is NSNull, is String, is NSNumber: return value
        default: return String(describing: value)
        }
    }

    private static func json(_ value: Any) -> String? {
        guard let data = try? JSONSerialization.data(withJSONObject: value) else { return nil }
        return String(data: data, encoding: .utf8)
    }
}

/// A Firebase listener that Kotlin can remove.
final class RemovableListener: NSObject, BridgeListener {
    private let onRemove: () -> Void

    init(_ onRemove: @escaping () -> Void) {
        self.onRemove = onRemove
    }

    func remove() {
        onRemove()
    }
}
