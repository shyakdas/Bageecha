import Shared
import SwiftUI

@main
struct iOSApp: App {
    init() {
        // Start the shared app's dependency graph before the first screen.
        BageechaIos.shared.start()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
