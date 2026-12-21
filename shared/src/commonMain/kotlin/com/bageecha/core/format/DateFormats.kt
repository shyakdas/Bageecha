package com.bageecha.core.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format.DayOfWeekNames
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char

/** English date and time formats. Translated formats come with the app translations. */
object DateFormats {
    /** "Monday, 21 December" */
    private val dayAndDate = LocalDate.Format {
        dayOfWeek(DayOfWeekNames.ENGLISH_FULL)
        chars(", ")
        day(padding = Padding.NONE)
        char(' ')
        monthName(MonthNames.ENGLISH_FULL)
    }

    fun dayAndDate(date: LocalDate): String = dayAndDate.format(date)

    /** "Mon" */
    fun shortDay(date: LocalDate): String = DayOfWeekNames.ENGLISH_ABBREVIATED.names[date.dayOfWeek.ordinal]

    /** "7:30 AM", or "7 AM" on the hour when [dropZeroMinutes] is set. */
    fun time(time: LocalTime, dropZeroMinutes: Boolean = false): String {
        val hour12 = (time.hour + HOURS_IN_HALF_DAY - 1) % HOURS_IN_HALF_DAY + 1
        val suffix = if (time.hour < HOURS_IN_HALF_DAY) "AM" else "PM"
        return if (dropZeroMinutes && time.minute == 0) {
            "$hour12 $suffix"
        } else {
            "$hour12:${time.minute.toString().padStart(2, '0')} $suffix"
        }
    }

    private const val HOURS_IN_HALF_DAY = 12
}
