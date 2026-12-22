package com.bageecha.feature.pushmessages

import com.bageecha.feature.pushmessages.domain.PushMessages
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives Firebase Cloud Messaging messages. Messages sent while the app is in the background are
 * shown by Firebase itself; this shows the ones that arrive while it is open. Bageecha only sends to
 * topics, so a new registration token just renews the topic subscription.
 */
class BageechaMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.notification
        PushNotificationPublisher(applicationContext).show(
            title = notification?.title ?: message.data[TITLE_KEY],
            body = notification?.body ?: message.data[BODY_KEY],
            open = message.data[PushMessages.OPEN_KEY],
        )
    }

    override fun onNewToken(token: String) {
        PushTopicSubscriber(FirebaseMessaging::getInstance).subscribe()
    }

    private companion object {
        // Data-only messages (sent with the Admin SDK) carry their text in these keys.
        const val TITLE_KEY = "title"
        const val BODY_KEY = "body"
    }
}
