import FirebaseAnalytics
import FirebaseAppCheck
import FirebaseCore
import FirebaseCrashlytics
import FirebasePerformance
import FirebaseRemoteConfig
import Foundation
import Shared
import UIKit

/// Starts Firebase when the build carries a GoogleService-Info.plist, copied from
/// iosApp/Firebase/GoogleService-Info.plist by the "Copy Firebase Config" build phase. Debug and
/// Release share one bundle id, so both report to the one Firebase iOS app. Without the plist
/// (CI, fresh clones) the app runs without Firebase: sign-in says it isn't set up and nothing is sent.
enum FirebaseSetup {
    /// Remote Config refetch interval: every launch in Debug, twice a day in Release.
    #if DEBUG
    private static let minimumFetchInterval: TimeInterval = 0
    #else
    private static let minimumFetchInterval: TimeInterval = 12 * 60 * 60
    #endif

    /// Configures Firebase and returns the telemetry the shared app logs through, or nil without the plist.
    static func start() -> IosFirebaseTelemetry? {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return nil }
        // App Check proves AI requests come from this app. Debug builds print a debug token to the
        // Xcode console for the Firebase console's App Check > Manage debug tokens; release builds
        // use Apple's DeviceCheck.
        #if DEBUG
        AppCheck.setAppCheckProviderFactory(AppCheckDebugProviderFactory())
        #else
        AppCheck.setAppCheckProviderFactory(DeviceCheckProviderFactory())
        #endif
        FirebaseApp.configure()

        let remoteConfig = RemoteConfig.remoteConfig()
        let settings = RemoteConfigSettings()
        settings.minimumFetchInterval = minimumFetchInterval
        remoteConfig.configSettings = settings
        remoteConfig.fetchAndActivate { _, _ in }
        PushMessaging.start()
        scheduleTestCrashIfAsked()

        return FirebaseTelemetry(remoteConfig: remoteConfig)
    }

    /// Debug builds only: launched with the `-BageechaTestCrash` argument (Edit Scheme > Run >
    /// Arguments), the app crashes 5 seconds after start so you can check Crashlytics. Run it without
    /// the debugger attached (stop in Xcode, then open the app from the home screen), then open the
    /// app again so the report is uploaded.
    private static func scheduleTestCrashIfAsked() {
        #if DEBUG
        guard ProcessInfo.processInfo.arguments.contains("-BageechaTestCrash") else { return }
        DispatchQueue.main.asyncAfter(deadline: .now() + 5) {
            fatalError("Test crash from a Bageecha debug build")
        }
        #endif
    }
}

/// The Swift Firebase pieces the shared app logs through (see IosFirebaseTelemetry in Kotlin).
final class FirebaseTelemetry: NSObject, IosFirebaseTelemetry {
    let analytics: AnalyticsTracker = FirebaseAnalyticsTracker()
    let crashReporter: CrashReporter = FirebaseCrashReporter()
    let performanceMonitor: PerformanceMonitor = FirebasePerformanceMonitor()
    let flagReader: IosRemoteFlagReader

    init(remoteConfig: RemoteConfig) {
        flagReader = FirebaseRemoteFlagReader(remoteConfig: remoteConfig)
    }
}

/// Sends the shared app's events and screen views to Firebase Analytics.
final class FirebaseAnalyticsTracker: NSObject, AnalyticsTracker {
    func logEvent(event: AnalyticsEvent) {
        Analytics.logEvent(event.name, parameters: event.params)
    }

    func logScreen(screenName: String) {
        Analytics.logEvent(
            AnalyticsEventScreenView,
            parameters: [AnalyticsParameterScreenName: screenName, AnalyticsParameterScreenClass: screenName]
        )
    }

    func setCollectionEnabled(enabled: Bool) {
        Analytics.setAnalyticsCollectionEnabled(enabled)
    }
}

/// Sends breadcrumbs and caught Kotlin errors to Crashlytics. Crashes are captured on their own.
final class FirebaseCrashReporter: NSObject, CrashReporter {
    func log(message: String) {
        Crashlytics.crashlytics().log(message)
    }

    /// Records the Kotlin type, message and stack, so Crashlytics groups reports by where they came from.
    func recordNonFatal(throwable: KotlinThrowable) {
        let model = ExceptionModel(
            name: BageechaIos.shared.throwableTypeName(throwable: throwable),
            reason: throwable.message ?? ""
        )
        model.stackTrace = BageechaIos.shared.throwableStackFrames(throwable: throwable)
            .map { StackFrame(symbol: $0, file: "", line: 0) }
        Crashlytics.crashlytics().record(exceptionModel: model)
    }

    /// The current screen, the last event and the like, attached to every later report.
    func setCustomKey(key: String, value: String) {
        Crashlytics.crashlytics().setCustomValue(value, forKey: key)
    }

    func setCollectionEnabled(enabled: Bool) {
        Crashlytics.crashlytics().setCrashlyticsCollectionEnabled(enabled)
    }
}

/// Custom traces for Firebase Performance Monitoring. App start and screen rendering are automatic.
final class FirebasePerformanceMonitor: NSObject, PerformanceMonitor {
    func createTrace(name: String) -> PerformanceTrace {
        FirebasePerformanceTrace(trace: Performance.sharedInstance().trace(name: name))
    }

    func setCollectionEnabled(enabled: Bool) {
        Performance.sharedInstance().isDataCollectionEnabled = enabled
    }
}

private final class FirebasePerformanceTrace: NSObject, PerformanceTrace {
    private let trace: Trace?

    init(trace: Trace?) {
        self.trace = trace
    }

    func start() {
        trace?.start()
    }

    func putMetric(name: String, value: Int64) {
        trace?.setValue(value, forMetric: name)
    }

    func putAttribute(name: String, value: String) {
        trace?.setValue(value, forAttribute: name)
    }

    func stop() {
        trace?.stop()
    }
}

/// Reads Remote Config values for the shared FeatureFlags; unknown keys fall back to the in-app default.
final class FirebaseRemoteFlagReader: NSObject, IosRemoteFlagReader {
    private let remoteConfig: RemoteConfig

    init(remoteConfig: RemoteConfig) {
        self.remoteConfig = remoteConfig
    }

    func boolValue(key: String, defaultValue: Bool) -> Bool {
        let value = remoteConfig.configValue(forKey: key)
        return value.source == .static ? defaultValue : value.boolValue
    }

    func longValue(key: String, defaultValue: Int64) -> Int64 {
        let value = remoteConfig.configValue(forKey: key)
        return value.source == .static ? defaultValue : value.numberValue.int64Value
    }

    func stringValue(key: String, defaultValue: String) -> String {
        let value = remoteConfig.configValue(forKey: key)
        return value.source == .static ? defaultValue : value.stringValue
    }
}
