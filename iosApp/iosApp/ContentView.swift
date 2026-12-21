import Shared
import SwiftUI
import UIKit

/// Hosts the shared Compose Multiplatform UI.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        BageechaIos.shared.mainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        // Compose handles the status bar, home indicator and keyboard insets itself.
        ComposeView()
            .ignoresSafeArea()
    }
}
