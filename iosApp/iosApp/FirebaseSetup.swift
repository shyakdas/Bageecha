import FirebaseAnalytics
import FirebaseCore
import FirebaseCrashlytics
import Foundation

/// Starts Firebase when the build carries a GoogleService-Info.plist, copied from
/// iosApp/Firebase/GoogleService-Info.plist by the "Copy Firebase Config" build phase. Debug and
/// Release share one bundle id, so both report to the one Firebase iOS app. Without the plist
/// (CI, fresh clones) the app runs without Firebase: sign-in says it isn't set up and nothing is sent.
enum FirebaseSetup {
    static func start() {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return }
        FirebaseApp.configure()
        Analytics.setAnalyticsCollectionEnabled(true)
        Crashlytics.crashlytics().setCrashlyticsCollectionEnabled(true)
    }
}
