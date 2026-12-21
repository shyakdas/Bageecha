package com.bageecha.feature.reminders.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalTime

/** The owner's care reminders. Scheduling real notifications comes with the backend work. */
interface ReminderRepository {
    fun observeReminders(): Flow<List<Reminder>>

    suspend fun setOn(reminderId: String, on: Boolean)

    suspend fun add(type: ReminderType, bedName: String, time: LocalTime): Reminder
}
