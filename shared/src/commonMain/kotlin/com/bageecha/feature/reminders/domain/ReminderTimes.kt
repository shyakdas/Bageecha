package com.bageecha.feature.reminders.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** When a repeating reminder goes off next. */
object ReminderTimes {
    private const val DAYS_IN_WEEK = 7

    /**
     * The first moment strictly after [after] that falls on one of [days] at [time] on the clock in
     * [timeZone], or null when no day is picked. A week ahead is always enough.
     */
    fun next(time: LocalTime, days: Set<DayOfWeek>, after: Instant, timeZone: TimeZone): Instant? {
        if (days.isEmpty()) return null
        val today = after.toLocalDateTime(timeZone).date
        return (0..DAYS_IN_WEEK).asSequence()
            .map { today.plus(DatePeriod(days = it)) }
            .filter { it.dayOfWeek in days }
            .map { LocalDateTime(it, time).toInstant(timeZone) }
            .firstOrNull { it > after }
    }

    /** The weekday as Apple's calendar numbers it: Sunday is 1, Saturday is 7. */
    fun appleWeekday(day: DayOfWeek): Int = day.isoDayNumber % DAYS_IN_WEEK + 1
}
