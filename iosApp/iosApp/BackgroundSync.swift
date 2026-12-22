import BackgroundTasks
import FirebaseCore
import FirebaseFirestore
import Foundation

/// Sends changes saved while offline once the phone is online again, even after the app is closed.
/// iOS decides when a background task runs, so sometimes the sync waits until the app next opens.
enum BackgroundSync {
    static let taskId = "io.github.shyakdas.bageecha.sync"

    /// Call once while the app starts, before it finishes launching.
    static func register() {
        BGTaskScheduler.shared.register(forTaskWithIdentifier: taskId, using: nil) { task in
            guard let task = task as? BGProcessingTask else { return }
            run(task)
        }
    }

    /// Asks iOS for a run with network once there are changes on the phone the cloud hasn't got yet.
    static func schedule() {
        let request = BGProcessingTaskRequest(identifier: taskId)
        request.requiresNetworkConnectivity = true
        request.requiresExternalPower = false
        try? BGTaskScheduler.shared.submit(request)
    }

    private static func run(_ task: BGProcessingTask) {
        guard FirebaseApp.app() != nil else { return task.setTaskCompleted(success: true) }
        var finished = false
        let finish: (Bool) -> Void = { success in
            DispatchQueue.main.async {
                guard !finished else { return }
                finished = true
                task.setTaskCompleted(success: success)
            }
        }
        task.expirationHandler = {
            schedule()
            finish(false)
        }
        Firestore.firestore().waitForPendingWrites { error in
            if error != nil { schedule() }
            finish(error == nil)
        }
    }
}
