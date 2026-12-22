package com.bageecha.feature.reminders.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** The signed-in owner's care reminders. Empty while signed out. */
interface ReminderRepository {
    fun observeReminders(): Flow<List<Reminder>>

    suspend fun setOn(reminderId: String, on: Boolean)

    suspend fun add(
        type: ReminderType,
        bedName: String?,
        time: LocalTime,
        days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    ): Reminder

    /** Changes what, where, when and which days; keeps it on or off as it was. */
    suspend fun update(
        reminderId: String,
        type: ReminderType,
        bedName: String?,
        time: LocalTime,
        days: Set<DayOfWeek>,
    )

    suspend fun delete(reminderId: String)
}
