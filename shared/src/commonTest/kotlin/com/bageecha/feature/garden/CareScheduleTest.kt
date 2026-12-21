package com.bageecha.feature.garden

import com.bageecha.feature.garden.domain.CareSchedule
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.testing.FixedClock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class CareScheduleTest {
    private val now = FixedClock.now()
    private val today = LocalDate(2026, 12, 21)

    private fun plant(
        waterEveryDays: Int = 2,
        wateredDaysAgo: Int? = null,
        feedEveryDays: Int? = null,
        issue: String? = null,
    ) = Plant(
        id = "p",
        name = "Tulsi",
        kind = PlantKind.Tulsi,
        bedId = "b",
        bedName = "Terrace pots",
        sunlight = Sunlight.FullSun,
        waterEveryDays = waterEveryDays,
        feedEveryDays = feedEveryDays,
        addedAt = now - 10.days,
        lastWateredAt = wateredDaysAgo?.let { now - it.days },
        lastFedAt = now - 10.days,
        issue = issue,
    )

    private fun tasks(vararg plants: Plant) = CareSchedule.tasksFor(plants.toList(), today, TimeZone.UTC)

    @Test
    fun waterIsDueOnTheDayAndLateAfter() {
        assertEquals(0, tasks(plant(waterEveryDays = 2, wateredDaysAgo = 2)).single().daysLate)
        assertEquals(3, tasks(plant(waterEveryDays = 2, wateredDaysAgo = 5)).single().daysLate)
        assertTrue(tasks(plant(waterEveryDays = 3, wateredDaysAgo = 1)).isEmpty())
    }

    @Test
    fun aNewPlantCountsFromTheDayItWasAdded() {
        assertEquals(8, tasks(plant(waterEveryDays = 2, wateredDaysAgo = null)).single().daysLate)
    }

    @Test
    fun wateredTodayStaysOnTheListAsDone() {
        val watered = plant().copy(lastWateredAt = now - 1.hours)
        assertTrue(tasks(watered).single().isDone)
    }

    @Test
    fun feedingOnlyForPlantsOnAFeedingSchedule() {
        assertEquals(
            listOf(CareAction.Feed),
            tasks(plant(waterEveryDays = 5, wateredDaysAgo = 1, feedEveryDays = 7)).map { it.action },
        )
    }

    @Test
    fun anIssueMeansADailyCheck() {
        val actions = tasks(plant(waterEveryDays = 5, wateredDaysAgo = 1, issue = "Yellow leaves")).map { it.action }
        assertEquals(listOf(CareAction.Check), actions)
    }

    @Test
    fun openAndLateJobsComeFirst() {
        val done = plant().copy(id = "done", name = "Aloe", lastWateredAt = now - 1.hours)
        val late = plant(wateredDaysAgo = 6).copy(id = "late", name = "Rose")
        val due = plant(wateredDaysAgo = 2).copy(id = "due", name = "Basil")
        assertEquals(listOf("late", "due", "done"), tasks(done, late, due).map { it.plantId })
    }
}
