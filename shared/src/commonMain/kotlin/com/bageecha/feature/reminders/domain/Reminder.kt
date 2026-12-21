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
    val title: String,
    val detail: String,
    val days: Set<DayOfWeek>,
    val isOn: Boolean = true,
)
