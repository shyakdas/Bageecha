import Shared
import SwiftUI

@main
struct iOSApp: App {
    init() {
        // Firebase first (when its plist is in the build), then the shared app's dependency graph.
        FirebaseSetup.start()
        BageechaIos.shared.start()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
