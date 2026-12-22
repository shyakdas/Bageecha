package com.bageecha.feature.garden.domain

import com.bageecha.core.time.localDate
import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.garden.domain.model.Plant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.time.Instant

/**
 * Works out today's list from each plant's schedule:
 * - Water: due [Plant.waterEveryDays] days after the last watering (or after the day it was added).
 * - Feed: the same with [Plant.feedEveryDays], only for plants fed on a schedule.
 * - Check: every day while the last health check found an issue.
 * A job done today stays on the list, marked done, until the day ends.
 */
object CareSchedule {
    fun tasksFor(plants: List<Plant>, today: LocalDate, timeZone: TimeZone): List<CareTask> {
        val day = Day(today, timeZone)
        return plants.flatMap { plant ->
            listOfNotNull(
                scheduled(plant, CareAction.Water, plant.lastWateredAt, plant.waterEveryDays, day),
                plant.feedEveryDays?.takeIf { it > 0 }?.let { every ->
                    scheduled(plant, CareAction.Feed, plant.lastFedAt, every, day)
                },
                check(plant, today, timeZone),
            )
        }
            .sortedWith(compareBy<CareTask> { it.isDone }.thenByDescending { it.daysLate }.thenBy { it.plantName })
    }

    /** Bed totals from its plants and today's open jobs. */
    fun summarise(bed: Bed, plants: List<Plant>, openPlantIds: Set<String>): Bed {
        val checked = plants.mapNotNull { it.healthPercent }
        return bed.copy(
            plantCount = plants.size,
            needCare = plants.count { it.id in openPlantIds },
            healthPercent = if (checked.isEmpty()) null else checked.sum() / checked.size,
            photo = plants.firstNotNullOfOrNull { it.photo },
        )
    }

    private fun scheduled(
        plant: Plant,
        action: CareAction,
        last: Instant?,
        everyDays: Int,
        day: Day,
    ): CareTask? {
        val lastDay = last?.localDate(day.zone)
        val due = (lastDay ?: plant.addedAt.localDate(day.zone)).plus(everyDays.coerceAtLeast(1), DateTimeUnit.DAY)
        return when {
            last != null && lastDay == day.date -> task(plant, action, doneAt = last)
            due > day.date -> null
            else -> task(plant, action, daysLate = due.daysUntil(day.date))
        }
    }

    private fun check(plant: Plant, today: LocalDate, timeZone: TimeZone): CareTask? {
        val issue = plant.issue ?: return null
        val checkedToday = plant.lastCheckedAt?.takeIf { it.localDate(timeZone) == today }
        return task(plant, CareAction.Check, doneAt = checkedToday, issue = issue)
    }

    private fun task(
        plant: Plant,
        action: CareAction,
        daysLate: Int = 0,
        doneAt: Instant? = null,
        issue: String? = null,
    ) = CareTask(
        plantId = plant.id,
        plantName = plant.name,
        bedName = plant.bedName,
        kind = plant.kind,
        action = action,
        daysLate = daysLate,
        doneAt = doneAt,
        issue = issue,
        photo = plant.photo,
    )

    /** Today's date in the owner's time zone. */
    private data class Day(val date: LocalDate, val zone: TimeZone)
}
