package com.bageecha.platform.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Sets every reminder again when alarms were lost or are now wrong: after the phone restarts,
 * after an app update, and when the time zone or the clock changes.
 */
class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in Actions) ReminderAlarms.rescheduleAll(context)
    }

    private companion object {
        val Actions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
        )
    }
}
