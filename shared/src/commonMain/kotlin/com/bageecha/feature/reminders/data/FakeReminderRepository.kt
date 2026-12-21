package com.bageecha.feature.reminders.data

import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.domain.ReminderRepository
import com.bageecha.feature.reminders.domain.ReminderType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** In-memory reminders matching the prototype. */
class FakeReminderRepository(
    reminders: List<Reminder> = SampleReminders,
) : ReminderRepository {
    private val reminders = MutableStateFlow(reminders)

    override fun observeReminders(): Flow<List<Reminder>> = reminders.asStateFlow()

    override suspend fun setOn(reminderId: String, on: Boolean) {
        reminders.update { all -> all.map { if (it.id == reminderId) it.copy(isOn = on) else it } }
    }

    override suspend fun add(type: ReminderType, bedName: String, time: LocalTime): Reminder {
        val reminder = Reminder(
            id = "added-${reminders.value.size + 1}",
            time = time,
            type = type,
            title = "${type.verb} ${bedName.lowercase()}",
            detail = "New · daily",
            days = DayOfWeek.entries.toSet(),
        )
        reminders.update { it + reminder }
        return reminder
    }

    private val ReminderType.verb: String
        get() = when (this) {
            ReminderType.Water -> "Water"
            ReminderType.Feed -> "Feed"
            ReminderType.Mist -> "Mist"
            ReminderType.Check -> "Check"
        }
}

@Suppress("MagicNumber")
private val SampleReminders = listOf(
    Reminder(
        "water",
        LocalTime(7, 0),
        ReminderType.Water,
        "Water terrace pots",
        "Daily · 85 plants",
        DayOfWeek.entries.toSet(),
    ),
    Reminder(
        "hibiscus",
        LocalTime(7, 30),
        ReminderType.Check,
        "Check the hibiscus",
        "Every 3 days",
        setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY),
    ),
    Reminder(
        "mist",
        LocalTime(18, 30),
        ReminderType.Mist,
        "Mist the ferns",
        "Daily · back fence",
        DayOfWeek.entries.toSet(),
    ),
    Reminder(
        "feed",
        LocalTime(18, 0),
        ReminderType.Feed,
        "Feed the roses",
        "Every Sunday",
        setOf(DayOfWeek.SUNDAY),
        isOn = false,
    ),
    Reminder(
        "beds",
        LocalTime(8, 0),
        ReminderType.Water,
        "Water front garden",
        "Every 2 days · 120 plants",
        setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
    ),
)
