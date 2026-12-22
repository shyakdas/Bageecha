package com.bageecha.core.format

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Day, month and AM/PM words in one app language. The app root reads them from the string
 * resources (see [com.bageecha.ui.locale.LocalDateNames]); [English] is the fallback and what the
 * tests use.
 */
data class DateNames(
    /** Monday first. */
    val daysFull: List<String>,
    /** Monday first. */
    val daysShort: List<String>,
    /** January first. */
    val monthsFull: List<String>,
    /** January first. */
    val monthsShort: List<String>,
    val am: String,
    val pm: String,
) {
    companion object {
        val English = DateNames(
            daysFull = words("Monday Tuesday Wednesday Thursday Friday Saturday Sunday"),
            daysShort = words("Mon Tue Wed Thu Fri Sat Sun"),
            monthsFull = words("January February March April May June July August September October November December"),
            monthsShort = words("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec"),
            am = "AM",
            pm = "PM",
        )

        private fun words(names: String): List<String> = names.split(' ')
    }
}

/** Date and time formats in the app language, given its [DateNames]. */
object DateFormats {
    /** "Monday, 21 December" */
    fun dayAndDate(
        date: LocalDate,
        names: DateNames = DateNames.English,
    ): String = "${names.daysFull.dayName(date.dayOfWeek)}, ${date.day} ${names.monthsFull.monthName(date)}"

    /** "Mon" */
    fun shortDay(
        date: LocalDate,
        names: DateNames = DateNames.English,
    ): String = shortDayName(date.dayOfWeek, names)

    /** "Mon" */
    fun shortDayName(
        day: DayOfWeek,
        names: DateNames = DateNames.English,
    ): String = names.daysShort.dayName(day)

    /** "3 Nov" */
    fun dayAndMonth(
        date: LocalDate,
        names: DateNames = DateNames.English,
    ): String = "${date.day} ${names.monthsShort.monthName(date)}"

    /** "7:30 AM", or "7 AM" on the hour when [dropZeroMinutes] is set. */
    fun time(
        time: LocalTime,
        dropZeroMinutes: Boolean = false,
        names: DateNames = DateNames.English,
    ): String {
        val hour12 = (time.hour + HOURS_IN_HALF_DAY - 1) % HOURS_IN_HALF_DAY + 1
        val suffix = if (time.hour < HOURS_IN_HALF_DAY) names.am else names.pm
        return if (dropZeroMinutes && time.minute == 0) {
            "$hour12 $suffix"
        } else {
            "$hour12:${time.minute.toString().padStart(2, '0')} $suffix"
        }
    }

    private fun List<String>.dayName(day: DayOfWeek): String =
        getOrElse(day.ordinal) { DateNames.English.daysFull[day.ordinal] }

    private fun List<String>.monthName(date: LocalDate): String =
        getOrElse(date.month.ordinal) { DateNames.English.monthsFull[date.month.ordinal] }

    private const val HOURS_IN_HALF_DAY = 12
}
