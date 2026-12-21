package com.bageecha.feature.reminders.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** The kinds of care a reminder can be for. */
enum class ReminderType { Water, Feed, Mist, Check }

/** A repeating care reminder. */
data class Reminder(
    val id: String,
    val time: LocalTime,
    val type: ReminderType,
    /** The bed it is for, or null for the whole garden. */
    val bedName: String?,
    val days: Set<DayOfWeek>,
    val isOn: Boolean = true,
) {
    val isDaily: Boolean get() = days.size == DayOfWeek.entries.size
}
