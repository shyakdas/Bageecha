package com.bageecha.platform.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.edit
import com.bageecha.feature.reminders.domain.ReminderAlarm
import com.bageecha.feature.reminders.domain.ReminderTimes
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A scheduled reminder as kept on the phone, so the alarm receivers can show it and set the next
 * one while the app is closed and nobody is loaded. Days are ISO numbers, Monday = 1.
 */
@Serializable
internal data class StoredAlarm(
    val id: String,
    val hour: Int,
    val minute: Int,
    val days: List<Int>,
    val title: String,
    val body: String,
) {
    val time: LocalTime get() = LocalTime(hour, minute)

    val weekDays: Set<DayOfWeek> get() = DayOfWeek.entries.filterTo(mutableSetOf()) { it.isoDayNumber in days }
}

internal fun ReminderAlarm.toStored() = StoredAlarm(
    id = id,
    hour = time.hour,
    minute = time.minute,
    days = days.map { it.isoDayNumber }.sorted(),
    title = title,
    body = body,
)

/**
 * Reminder alarms with AlarmManager: inexact `setAndAllowWhileIdle`, so no exact-alarm permission
 * is needed and the phone may move one by a few minutes to save battery. Each alarm sets the next.
 */
internal object ReminderAlarms {
    const val ACTION_FIRE = "com.bageecha.reminders.FIRE"
    const val EXTRA_ID = "reminder_id"
    private const val PREFS = "bageecha_reminder_alarms"
    private const val KEY_ALARMS = "alarms"
    private val json = Json { ignoreUnknownKeys = true }
    private val alarmList = ListSerializer(StoredAlarm.serializer())

    fun all(context: Context): List<StoredAlarm> {
        val saved = prefs(context).getString(KEY_ALARMS, null) ?: return emptyList()
        return runCatching { json.decodeFromString(alarmList, saved) }.getOrDefault(emptyList())
    }

    fun find(context: Context, id: String): StoredAlarm? = all(context).firstOrNull { it.id == id }

    /** Keeps exactly [alarms]: cancels the ones no longer wanted and sets each one's next time. */
    fun replaceAll(context: Context, alarms: List<StoredAlarm>) {
        val wanted = alarms.map { it.id }.toSet()
        all(context).filterNot { it.id in wanted }.forEach { cancel(context, it.id) }
        prefs(context).edit { putString(KEY_ALARMS, json.encodeToString(alarmList, alarms)) }
        alarms.forEach { scheduleNext(context, it) }
    }

    /** After a restart, an app update or a change of time zone or clock. */
    fun rescheduleAll(context: Context) = all(context).forEach { scheduleNext(context, it) }

    fun scheduleNext(context: Context, alarm: StoredAlarm, after: Instant = Clock.System.now()) {
        val at = ReminderTimes.next(alarm.time, alarm.weekDays, after, TimeZone.currentSystemDefault())
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        if (at == null) {
            manager.cancel(fireIntent(context, alarm.id))
        } else {
            val fire = fireIntent(context, alarm.id)
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilliseconds(), fire)
        }
    }

    private fun cancel(context: Context, id: String) {
        context.getSystemService(AlarmManager::class.java)?.cancel(fireIntent(context, id))
    }

    /** One pending intent per reminder: the reminder's id in the data makes each one distinct. */
    private fun fireIntent(context: Context, id: String): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
            .setAction(ACTION_FIRE)
            .setData(Uri.Builder().scheme("bageecha").authority("reminder").appendPath(id).build())
            .putExtra(EXTRA_ID, id)
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
