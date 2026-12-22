import FirebaseMessaging
import Foundation
import Shared
import UIKit

/// Push messages for news and update notes, sent from the Firebase console to the "updates" topic.
/// Firebase swaps in the APNs token on its own; the app also needs the Push Notifications capability
/// and an APNs key uploaded to Firebase before messages arrive (docs/firebase-features.md).
enum PushMessaging {
    private static let delegate = TopicSubscriber()

    static func start() {
        Messaging.messaging().delegate = delegate
        DispatchQueue.main.async {
            UIApplication.shared.registerForRemoteNotifications()
        }
    }

    /// The "open" value a tapped push message carries, if any.
    static func open(from userInfo: [AnyHashable: Any]) -> String? {
        userInfo[BageechaIos.shared.pushOpenKey] as? String
    }
}

/// Subscribes to the updates topic once Firebase has a registration token for this install.
private final class TopicSubscriber: NSObject, MessagingDelegate {
    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        guard fcmToken != nil else { return }
        messaging.subscribe(toTopic: BageechaIos.shared.pushTopic)
    }
}
