import FirebaseAuth
import FirebaseCore
import GoogleSignIn
import Shared
import SwiftUI

@main
struct iOSApp: App {
    init() {
        // Firebase first (when its plist is in the build), then the background sync task and the
        // reminder notifications' delegate, then the shared app's dependency graph with the Swift
        // Firebase, camera, speech and location bridges.
        FirebaseSetup.start()
        BackgroundSync.register()
        ReminderNotifications.register()
        BageechaIos.shared.start(
            auth: FirebaseAuthBridge(),
            firestore: FirestoreBridgeImpl(),
            photos: PlantPhotoBridgeImpl(),
            speech: SpeechBridgeImpl(),
            location: CoreLocationBridge()
        )
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in
                    // Phone sign-in's web check and Google sign-in both come back through a URL.
                    if FirebaseApp.app() != nil, Auth.auth().canHandle(url) { return }
                    GIDSignIn.sharedInstance.handle(url)
                }
        }
    }
}
