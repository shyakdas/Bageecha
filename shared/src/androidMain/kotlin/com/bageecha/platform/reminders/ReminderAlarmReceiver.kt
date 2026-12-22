package com.bageecha.platform.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/** A reminder's time has come: shows its notification and sets it for its next day. */
class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderAlarms.ACTION_FIRE) return
        val alarm = intent.getStringExtra(ReminderAlarms.EXTRA_ID)?.let { ReminderAlarms.find(context, it) } ?: return
        ReminderNotifications.show(context, alarm)
        // From a minute on, so the alarm that just went off is not set for the same time again.
        ReminderAlarms.scheduleNext(context, alarm, after = Clock.System.now() + 1.minutes)
    }
}
