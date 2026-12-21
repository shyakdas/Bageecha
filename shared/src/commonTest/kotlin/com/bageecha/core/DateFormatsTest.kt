package com.bageecha.core

import com.bageecha.core.format.DateFormats
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DateFormatsTest {
    @Test
    fun formatsTheDayLikeThePrototype() {
        assertEquals("Monday, 21 December", DateFormats.dayAndDate(LocalDate(2026, 12, 21)))
        assertEquals("Sun", DateFormats.shortDay(LocalDate(2026, 12, 27)))
    }

    @Test
    fun formatsTwelveHourTimes() {
        assertEquals("7:30 AM", DateFormats.time(LocalTime(7, 30)))
        assertEquals("6 PM", DateFormats.time(LocalTime(18, 0), dropZeroMinutes = true))
        assertEquals("12:05 AM", DateFormats.time(LocalTime(0, 5)))
        assertEquals("12 PM", DateFormats.time(LocalTime(12, 0), dropZeroMinutes = true))
    }
}
