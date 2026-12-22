import Shared
import UserNotifications

/// Shows care reminders and push messages while Bageecha is open too (iOS hides them by default when
/// the app is in front), opens the Reminders tab when a reminder is tapped, and the screen a tapped
/// push message names. The shared Kotlin code schedules the reminders; Firebase sends the pushes.
final class ReminderNotifications: NSObject, UNUserNotificationCenterDelegate {
    static let shared = ReminderNotifications()

    /// Becomes the notification center's delegate; call once, early in the app's start.
    static func register() {
        UNUserNotificationCenter.current().delegate = shared
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .list, .sound])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        BageechaIos.shared.notificationTapped(identifier: response.notification.request.identifier)
        BageechaIos.shared.openFromPush(open: PushMessaging.open(from: response.notification.request.content.userInfo))
        completionHandler()
    }
}
