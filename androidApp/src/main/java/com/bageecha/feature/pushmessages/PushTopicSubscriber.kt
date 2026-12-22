package com.bageecha.feature.pushmessages

import android.util.Log
import com.bageecha.feature.pushmessages.domain.PushMessages
import com.google.firebase.messaging.FirebaseMessaging

/**
 * Subscribes this install to [PushMessages.UPDATES_TOPIC]. Builds with the placeholder Firebase config
 * turn messaging's auto-init off in the manifest and are left alone, so they never ask Firebase for a
 * token. Firebase keeps the subscription, so calling this on every launch is cheap.
 */
internal class PushTopicSubscriber(private val messaging: () -> FirebaseMessaging) {
    fun subscribe() {
        val instance = messaging()
        if (!instance.isAutoInitEnabled) return
        instance.subscribeToTopic(PushMessages.UPDATES_TOPIC).addOnFailureListener { error ->
            Log.w(LOG_TAG, "Could not subscribe to ${PushMessages.UPDATES_TOPIC}", error)
        }
    }

    private companion object {
        const val LOG_TAG = "PushTopics"
    }
}
