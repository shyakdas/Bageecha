package com.bageecha.platform.reminders

import android.content.Context
import com.bageecha.feature.reminders.domain.ReminderPlan
import com.bageecha.feature.reminders.domain.ReminderScheduler

/** Care reminders as Android notifications, set with AlarmManager on the "Care reminders" channel. */
internal class AndroidReminderScheduler(private val context: Context) : ReminderScheduler {
    override fun sync(plan: ReminderPlan) {
        ReminderNotifications.createChannel(context, plan.channelName, plan.channelDescription)
        ReminderAlarms.replaceAll(context, plan.alarms.map { it.toStored() })
    }
}
