package com.bageecha.ui.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay

/**
 * Reminders are what Bageecha is for, so Today asks the phone to allow notifications whenever the app
 * lands there with them off and the phone can still show its prompt: once per app run, so moving between
 * tabs doesn't ask again. Android stops showing the prompt after two refusals and iOS after one; from
 * then on Today keeps a note with a button to the phone's settings instead (see `TodayScreen`).
 */
@Composable
fun AskNotificationsOnToday(permission: NotificationPermission) {
    LaunchedEffect(permission.isGranted, permission.canAskPhone) {
        if (!NotificationAsk.shouldAsk(permission.isGranted, permission.canAskPhone)) return@LaunchedEffect
        // A short pause so the prompt doesn't cover Today before it has drawn.
        delay(NotificationAsk.DELAY_MILLIS)
        NotificationAsk.askedThisRun = true
        permission.request()
    }
}

/** The once-per-run rule, kept apart from Compose so it can be tested. */
object NotificationAsk {
    const val DELAY_MILLIS = 700L

    /** Set once the prompt has been shown since the app started. */
    var askedThisRun: Boolean = false

    fun shouldAsk(
        isGranted: Boolean,
        canAskPhone: Boolean,
        askedAlready: Boolean = askedThisRun,
    ): Boolean = !askedAlready && !isGranted && canAskPhone
}

/** What Today's "Turn on" does: the phone's prompt while it can still show, else the phone's settings. */
fun NotificationPermission.turnOn() {
    if (canAskPhone) request() else openSettings()
}
