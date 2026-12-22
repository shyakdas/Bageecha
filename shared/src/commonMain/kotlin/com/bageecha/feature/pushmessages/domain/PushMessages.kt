package com.bageecha.feature.pushmessages.domain

import com.bageecha.navigation.AppDestination
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Push messages for news, tips and update notes, sent from the Firebase console to [UPDATES_TOPIC].
 * A message can carry the custom data key [OPEN_KEY] to open a screen when it is tapped; any other
 * value, or none, just opens the app. Same topic and key as Picmorrow.
 */
object PushMessages {
    /** The topic every install subscribes to. Send campaigns to this topic in the Firebase console. */
    const val UPDATES_TOPIC = "updates"

    /** Custom data key that names the screen a tap opens. */
    const val OPEN_KEY = "open"

    private val destinations: Map<String, AppDestination> =
        mapOf(
            "today" to AppDestination.Today,
            "garden" to AppDestination.Garden,
            "reminders" to AppDestination.Reminders,
            "settings" to AppDestination.Settings,
            "scan" to AppDestination.Scan,
            "add-plant" to AppDestination.AddPlant,
            "plus" to AppDestination.Plus,
        )

    /** The values [OPEN_KEY] accepts, for the docs and the Firebase console. */
    val openValues: Set<String> get() = destinations.keys

    /** The screen for an [OPEN_KEY] value, or null to open the app on its usual first screen. */
    fun destinationFor(open: String?): AppDestination? = open?.trim()?.lowercase()?.let(destinations::get)

    private val pending = Channel<String>(Channel.BUFFERED)

    /** [OPEN_KEY] values of tapped messages, for the app root to open once someone is signed in. */
    val opens: Flow<String> = pending.receiveAsFlow()

    /** Called by the platform when a message is tapped; a value [destinationFor] doesn't know is dropped. */
    fun open(open: String?) {
        val value = open?.trim()?.lowercase() ?: return
        if (value in destinations) pending.trySend(value)
    }
}
