package com.bageecha.feature.reminders.domain

import com.bageecha.feature.settings.domain.AppLanguage
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** One reminder as the phone schedules it, with its notification text already in the app language. */
data class ReminderAlarm(
    val id: String,
    val time: LocalTime,
    val days: Set<DayOfWeek>,
    val title: String,
    val body: String,
)

/**
 * Everything the phone should have scheduled: the reminders that are on, and the name and
 * description of Android's notification channel in the app language. No alarms means none at all.
 */
data class ReminderPlan(
    val alarms: List<ReminderAlarm>,
    val channelName: String,
    val channelDescription: String,
)

/**
 * Schedules care reminders as phone notifications: Android's AlarmManager, iOS's
 * UNUserNotificationCenter. Each [sync] replaces whatever was scheduled before.
 */
interface ReminderScheduler {
    fun sync(plan: ReminderPlan)
}

/** The notification text for each reminder, in the app language. */
interface ReminderTexts {
    suspend fun notice(reminder: Reminder, language: AppLanguage): ReminderNotice

    suspend fun channel(language: AppLanguage): ReminderNotice
}

/** A notification's title and body, or the channel's name and description. */
data class ReminderNotice(val title: String, val body: String)
