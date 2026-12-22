package com.bageecha.ui.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/** Whether the phone lets Bageecha show notifications, and how to ask. Values are Compose state. */
@Stable
interface NotificationPermission {
    /** True when reminders can show; also true while the phone has not answered yet. */
    val isGranted: Boolean

    /**
     * True while the phone's own prompt can still be shown. Android 13+ stops showing it after two
     * refusals, iOS after one; older Android never needs it. Then only the phone's Settings can help.
     */
    val canAskPhone: Boolean

    /** Shows the phone's own prompt to allow notifications. */
    fun request()

    /** Opens Bageecha's notification settings on the phone. */
    fun openSettings()
}

/** The notification permission, kept up to date (also after a visit to Settings). */
@Composable
expect fun rememberNotificationPermission(): NotificationPermission

/** Asks the phone to allow notifications when it still can and hasn't allowed them yet. */
fun NotificationPermission.askIfNeeded() {
    if (!isGranted && canAskPhone) request()
}
