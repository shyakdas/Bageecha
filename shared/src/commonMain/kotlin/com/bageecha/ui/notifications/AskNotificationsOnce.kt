package com.bageecha.ui.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.bageecha.core.data.KeyValueStore
import kotlinx.coroutines.delay
import org.koin.compose.koinInject

/**
 * Asks the phone to allow notifications once, the first time Today opens after sign-in, so reminders
 * work without a trip to the phone's settings. Asking again later stays with Reminders and Settings.
 */
@Composable
fun AskNotificationsOnce(store: KeyValueStore = koinInject()) {
    val permission = rememberNotificationPermission()
    LaunchedEffect(permission.isGranted, permission.canAskPhone) {
        if (!NotificationAskOnce.shouldAsk(store, permission.isGranted, permission.canAskPhone)) return@LaunchedEffect
        // A short pause so the prompt doesn't cover Today before it has drawn.
        delay(NotificationAskOnce.DELAY_MILLIS)
        store.putString(NotificationAskOnce.KEY, "asked")
        permission.request()
    }
}

/** The once-only rule, kept apart from Compose so it can be tested. */
object NotificationAskOnce {
    const val KEY = "notifications_asked_at_start"
    const val DELAY_MILLIS = 700L

    fun shouldAsk(store: KeyValueStore, isGranted: Boolean, canAskPhone: Boolean): Boolean =
        store.getString(KEY) == null && !isGranted && canAskPhone
}
