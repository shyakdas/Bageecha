package com.bageecha.feature.reminders

import com.bageecha.feature.reminders.data.wording
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.domain.ReminderType
import com.bageecha.resources.Res
import com.bageecha.resources.reminder_notice_check_body
import com.bageecha.resources.reminder_notice_check_garden
import com.bageecha.resources.reminder_notice_feed_bed
import com.bageecha.resources.reminder_notice_mist_garden
import com.bageecha.resources.reminder_notice_water_bed
import com.bageecha.resources.reminder_notice_water_body
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReminderWordingTest {
    private fun reminder(type: ReminderType, bed: String?) =
        Reminder(id = "r", time = LocalTime(7, 0), type = type, bedName = bed, days = DayOfWeek.entries.toSet())

    @Test
    fun aBedReminderNamesTheBed() {
        val wording = reminder(ReminderType.Water, "Terrace pots").wording()
        assertEquals(Res.string.reminder_notice_water_bed, wording.title)
        assertEquals("Terrace pots", wording.bedName)
        assertEquals(Res.string.reminder_notice_water_body, wording.body)
    }

    @Test
    fun aWholeGardenReminderSaysGarden() {
        val wording = reminder(ReminderType.Check, null).wording()
        assertEquals(Res.string.reminder_notice_check_garden, wording.title)
        assertNull(wording.bedName)
        assertEquals(Res.string.reminder_notice_check_body, wording.body)
    }

    @Test
    fun aBlankBedCountsAsTheWholeGarden() {
        val wording = reminder(ReminderType.Mist, "  ").wording()
        assertEquals(Res.string.reminder_notice_mist_garden, wording.title)
        assertNull(wording.bedName)
    }

    @Test
    fun eachKindHasItsOwnTitle() {
        assertEquals(Res.string.reminder_notice_feed_bed, reminder(ReminderType.Feed, "Herbs").wording().title)
    }
}
