package com.bageecha.screens

import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.feature.garden.domain.model.BedWithPlants
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareEvent
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.domain.ReminderType
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** A small garden drawn only in screenshot tests; the app itself starts with an empty garden. */
internal object SampleData {
    val now: Instant = Instant.parse("2026-12-21T13:00:00Z")

    val tasks = listOf(
        task("money", "Money plant", "Terrace pots", PlantKind.Money, CareAction.Water, daysLate = 2),
        task("tulsi", "Tulsi", "Terrace pots", PlantKind.Tulsi, CareAction.Water),
        task("fern", "Boston fern", "Back fence", PlantKind.Fern, CareAction.Water),
        task("jasmine", "Jasmine", "Front garden", PlantKind.Jasmine, CareAction.Water, doneAt = now - 6.hours),
        task("rose", "Desi rose", "Front garden", PlantKind.Rose, CareAction.Check, issue = "Black spots"),
        task("hibiscus", "Hibiscus", "Front garden", PlantKind.Hibiscus, CareAction.Feed, daysLate = 1),
    )

    val beds = listOf(
        Bed("terrace", "Terrace pots", PlantKind.Money, plantCount = 24, needCare = 2, healthPercent = 92),
        Bed("front", "Front garden", PlantKind.Hibiscus, plantCount = 18, needCare = 2, healthPercent = null),
        Bed("back", "Back fence", PlantKind.Fern, plantCount = 9, needCare = 1, healthPercent = 88),
        Bed("herbs", "Kitchen herbs", PlantKind.Herbs, plantCount = 6, needCare = 0, healthPercent = 95),
    )

    val rose = Plant(
        id = "rose",
        name = "Desi rose",
        kind = PlantKind.Rose,
        bedId = "front",
        bedName = "Front garden",
        sunlight = Sunlight.FullSun,
        waterEveryDays = 2,
        feedEveryDays = 14,
        addedAt = now - 40.days,
        lastWateredAt = now - 1.days,
        lastFedAt = now - 9.days,
        healthPercent = 72,
        issue = "Black spots",
        history = listOf(
            CareEvent("water-2026-12-20", CareEventType.Water, now - 1.days),
            CareEvent("feed-2026-12-12", CareEventType.Feed, now - 9.days),
            CareEvent("added", CareEventType.Added, now - 40.days, detail = "Front garden"),
        ),
    )

    val frontBed =
        BedWithPlants(
            beds[1],
            listOf(rose, rose.copy(id = "hibiscus", name = "Hibiscus", kind = PlantKind.Hibiscus, issue = null)),
        )

    val reminders = listOf(
        Reminder("1", LocalTime(7, 0), ReminderType.Water, bedName = "Terrace pots", days = DayOfWeek.entries.toSet()),
        Reminder(
            "2",
            LocalTime(8, 0),
            ReminderType.Mist,
            bedName = null,
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
        ),
        Reminder(
            "3",
            LocalTime(18, 0),
            ReminderType.Check,
            bedName = "Front garden",
            days = DayOfWeek.entries.toSet(),
            isOn = false,
        ),
    )

    @Suppress("LongParameterList")
    private fun task(
        id: String,
        name: String,
        bed: String,
        kind: PlantKind,
        action: CareAction,
        daysLate: Int = 0,
        doneAt: Instant? = null,
        issue: String? = null,
    ) = CareTask(id, name, bed, kind, action, daysLate = daysLate, doneAt = doneAt, issue = issue)
}
