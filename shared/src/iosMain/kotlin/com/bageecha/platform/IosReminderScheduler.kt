package com.bageecha.platform

import com.bageecha.feature.reminders.domain.ReminderAlarm
import com.bageecha.feature.reminders.domain.ReminderPlan
import com.bageecha.feature.reminders.domain.ReminderScheduler
import com.bageecha.feature.reminders.domain.ReminderTimes
import kotlinx.datetime.DayOfWeek
import platform.Foundation.NSDateComponents
import platform.Foundation.NSUserDefaults
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter

/**
 * Care reminders as iOS local notifications: a repeating calendar trigger per reminder, one for an
 * every-day reminder or one per picked weekday ("reminder-<id>-<weekday>"). iOS keeps them while
 * the app is closed and after a restart. The ids scheduled last time are kept so the ones no longer
 * wanted can be taken away.
 */
internal class IosReminderScheduler : ReminderScheduler {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun sync(plan: ReminderPlan) {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        val requests = plan.alarms.flatMap { it.requests() }
        val wanted = requests.map { it.identifier }.toSet()
        val before = defaults.stringForKey(KEY_IDS)?.split(SEPARATOR)?.filter { it.isNotEmpty() }.orEmpty()
        val stale = before.filterNot { it in wanted }
        if (stale.isNotEmpty()) center.removePendingNotificationRequestsWithIdentifiers(stale)
        // A request with an id that is already pending replaces it, with the new time and text.
        requests.forEach { center.addNotificationRequest(it, withCompletionHandler = null) }
        defaults.setObject(wanted.joinToString(SEPARATOR), forKey = KEY_IDS)
    }

    private companion object {
        const val KEY_IDS = "bageecha.reminder_notification_ids"
        const val SEPARATOR = ","
    }
}

/** The prefix of every reminder notification's id; tapping one opens Reminders. */
internal const val REMINDER_NOTIFICATION_PREFIX = "reminder-"

private fun ReminderAlarm.requests(): List<UNNotificationRequest> {
    val content = UNMutableNotificationContent()
    content.setTitle(title)
    content.setBody(body)
    content.setSound(UNNotificationSound.defaultSound)
    // Null stands for every day: one trigger with no weekday.
    val weekdays: List<DayOfWeek?> = if (days.size == DayOfWeek.entries.size) listOf(null) else days.sorted()
    return weekdays.map { day ->
        val components = NSDateComponents()
        if (day != null) components.weekday = ReminderTimes.appleWeekday(day).toLong()
        components.hour = time.hour.toLong()
        components.minute = time.minute.toLong()
        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components, repeats = true)
        val suffix = day?.let { ReminderTimes.appleWeekday(it).toString() } ?: "daily"
        UNNotificationRequest.requestWithIdentifier(
            "$REMINDER_NOTIFICATION_PREFIX$id-$suffix",
            content = content,
            trigger = trigger,
        )
    }
}
