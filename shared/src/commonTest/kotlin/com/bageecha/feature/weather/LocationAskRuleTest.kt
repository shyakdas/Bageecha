package com.bageecha.feature.weather

import com.bageecha.feature.weather.domain.LocationAskRule
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class LocationAskRuleTest {
    private val zone = TimeZone.of("Asia/Kolkata")

    /** Monday 21 December 2026, 09:00 in Kolkata. */
    private val monday = Instant.parse("2026-12-21T03:30:00Z").toEpochMilliseconds()

    private fun at(offset: Duration) = monday + offset.inWholeMilliseconds

    @Test
    fun asksTheFirstTime() {
        assertTrue(LocationAskRule.shouldAsk(monday, emptyList(), zone))
    }

    @Test
    fun neverAsksTwiceOnOneDay() {
        assertFalse(LocationAskRule.shouldAsk(at(10.hours), listOf(monday), zone))
    }

    @Test
    fun asksAgainTheNextDay() {
        // 23:30 the same evening is still Monday; 00:30 is Tuesday.
        assertFalse(LocationAskRule.shouldAsk(at(14.hours + 30.minutes), listOf(monday), zone))
        assertTrue(LocationAskRule.shouldAsk(at(15.hours + 30.minutes), listOf(monday), zone))
    }

    @Test
    fun asksAtMostTwiceInSevenDays() {
        val asked = listOf(monday, at(1.days))
        assertFalse(LocationAskRule.shouldAsk(at(3.days), asked, zone))
        assertFalse(LocationAskRule.shouldAsk(at(6.days + 23.hours), asked, zone))
        // Seven days after the first ask, only one ask is left in the window.
        assertTrue(LocationAskRule.shouldAsk(at(7.days), asked, zone))
    }

    @Test
    fun keepsOnlyTheLastSevenDaysOfAsks() {
        val asked = listOf(at(-10.days), at(-6.days), at(-1.days))
        assertEquals(listOf(at(-6.days), at(-1.days)), LocationAskRule.recentAsks(monday, asked))
    }
}
