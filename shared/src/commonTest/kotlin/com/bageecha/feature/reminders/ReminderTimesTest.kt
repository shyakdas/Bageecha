package com.bageecha.feature.reminders

import com.bageecha.feature.reminders.domain.ReminderTimes
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ReminderTimesTest {
    private val everyDay = DayOfWeek.entries.toSet()
    private val seven = LocalTime(7, 0)

    // Monday 21 December 2026.
    private val mondayAt1 = Instant.parse("2026-12-21T01:00:00Z")
    private val mondayAt8 = Instant.parse("2026-12-21T08:00:00Z")

    @Test
    fun laterTodayWhenTheTimeIsStillAhead() {
        val next = ReminderTimes.next(seven, everyDay, mondayAt1, TimeZone.UTC)
        assertEquals(Instant.parse("2026-12-21T07:00:00Z"), next)
    }

    @Test
    fun tomorrowWhenTodaysTimeHasPassed() {
        val next = ReminderTimes.next(seven, everyDay, mondayAt8, TimeZone.UTC)
        assertEquals(Instant.parse("2026-12-22T07:00:00Z"), next)
    }

    @Test
    fun skipsToTheNextPickedDay() {
        val next = ReminderTimes.next(seven, setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), mondayAt8, TimeZone.UTC)
        assertEquals(Instant.parse("2026-12-24T07:00:00Z"), next)
    }

    @Test
    fun aWeekOnWhenOnlyTodayIsPickedAndItHasPassed() {
        val next = ReminderTimes.next(seven, setOf(DayOfWeek.MONDAY), mondayAt8, TimeZone.UTC)
        assertEquals(Instant.parse("2026-12-28T07:00:00Z"), next)
    }

    @Test
    fun theExactMomentCountsAsPassed() {
        val atSeven = Instant.parse("2026-12-21T07:00:00Z")
        val next = ReminderTimes.next(seven, setOf(DayOfWeek.MONDAY), atSeven, TimeZone.UTC)
        assertEquals(Instant.parse("2026-12-28T07:00:00Z"), next)
    }

    @Test
    fun usesTheClockInTheGivenTimeZone() {
        // 18:30 UTC on Monday is already Tuesday midnight in India.
        val india = TimeZone.of("Asia/Kolkata")
        val mondayEvening = Instant.parse("2026-12-21T18:30:00Z")
        assertEquals(
            Instant.parse("2026-12-22T01:30:00Z"),
            ReminderTimes.next(seven, everyDay, mondayEvening, india),
        )
        assertEquals(
            Instant.parse("2026-12-24T01:30:00Z"),
            ReminderTimes.next(seven, setOf(DayOfWeek.THURSDAY), mondayEvening, india),
        )
    }

    @Test
    fun keepsTheWallClockTimeAcrossADaylightSavingChange() {
        // Britain moves its clocks forward on Sunday 28 March 2027: 07:00 is then 06:00 UTC.
        val london = TimeZone.of("Europe/London")
        val saturday = Instant.parse("2027-03-27T08:00:00Z")
        assertEquals(Instant.parse("2027-03-28T06:00:00Z"), ReminderTimes.next(seven, everyDay, saturday, london))
    }

    @Test
    fun noDayPickedMeansNoTime() {
        assertNull(ReminderTimes.next(seven, emptySet(), mondayAt1, TimeZone.UTC))
    }

    @Test
    fun appleCountsTheWeekFromSunday() {
        assertEquals(1, ReminderTimes.appleWeekday(DayOfWeek.SUNDAY))
        assertEquals(2, ReminderTimes.appleWeekday(DayOfWeek.MONDAY))
        assertEquals(7, ReminderTimes.appleWeekday(DayOfWeek.SATURDAY))
    }
}
