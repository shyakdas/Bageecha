package com.bageecha.feature.garden.data

import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareEvent
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.garden.domain.model.Diagnosis
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight

/** Fake garden used until the backend exists: the prototype's 500 plants in six beds. */
@Suppress("MagicNumber")
object SampleGarden {
    const val HibiscusId = "hibiscus"

    val beds = listOf(
        Bed("front", "Front garden", PlantKind.Hibiscus, 120, 3, 82, HibiscusId),
        Bed("terrace", "Terrace pots", PlantKind.Tulsi, 85, 2, 88, "tulsi"),
        Bed("roses", "Rose bed", PlantKind.Rose, 40, 0, 95, "rosebed"),
        Bed("herbs", "Kitchen herbs", PlantKind.Herbs, 24, 1, 90, "herbs"),
        Bed("fence", "Back fence", PlantKind.Fern, 150, 4, 74, "fern"),
        Bed("nursery", "Nursery", PlantKind.Money, 81, 1, 91, "money"),
    )

    val tasks = listOf(
        CareTask("t-money", "money", "Money plant", "Bed 3 · dry for 3 days", PlantKind.Money, CareAction.Water),
        CareTask("t-tulsi", "tulsi", "Tulsi", "Terrace pots · due today", PlantKind.Tulsi, CareAction.Water),
        CareTask("t-fern", "fern", "Boston fern", "Back fence · likes misting", PlantKind.Fern, CareAction.Water),
        CareTask(
            "t-aloe",
            "aloe",
            "Aloe vera",
            "Terrace pots · watered 7:05 AM",
            PlantKind.Herbs,
            CareAction.Water,
            isDone = true,
        ),
        CareTask(
            "t-curry",
            "curry",
            "Curry leaf",
            "Kitchen herbs · watered 7:08 AM",
            PlantKind.Herbs,
            CareAction.Water,
            isDone = true,
        ),
        CareTask(
            "t-snake",
            "snake",
            "Snake plant",
            "Nursery · watered 7:12 AM",
            PlantKind.Money,
            CareAction.Water,
            isDone = true,
        ),
        CareTask(
            "t-hibiscus",
            HibiscusId,
            "Hibiscus",
            "Bed 2 · front garden",
            PlantKind.Hibiscus,
            CareAction.Check,
            issue = "Yellow leaves",
        ),
        CareTask("t-rose", "rose", "Desi rose", "Rose bed", PlantKind.Rose, CareAction.Check, issue = "Black spots"),
        CareTask(
            "t-jasmine",
            "jasmine",
            "Jasmine",
            "Front garden · looked fine",
            PlantKind.Jasmine,
            CareAction.Check,
            isDone = true,
        ),
        CareTask("t-rosebed", "rosebed", "Rose bed", "40 plants · every Sunday", PlantKind.Rose, CareAction.Feed),
        CareTask("t-herbs", "herbs", "Kitchen herbs", "Mint, coriander, curry leaf", PlantKind.Herbs, CareAction.Feed),
        CareTask(
            "t-seedlings",
            "money",
            "Nursery seedlings",
            "Fed with compost tea",
            PlantKind.Money,
            CareAction.Feed,
            isDone = true,
        ),
    )

    val hibiscus = Plant(
        id = HibiscusId,
        name = "Hibiscus",
        kind = PlantKind.Hibiscus,
        bedId = "front",
        bedName = "Bed 2",
        place = "front garden",
        lastCare = "watered today 7:10 AM",
        waterEveryDays = 3,
        sunlight = Sunlight.Morning,
        healthPercent = 64,
        sticker = "H-24",
        diagnosis = Diagnosis(
            title = "Yellow leaves from too much water",
            steps = listOf(
                "Water every 3 days, not daily.",
                "Move it to morning sun for a week.",
                "Pick off the yellow leaves.",
            ),
            confidencePercent = 92,
        ),
        history = listOf(
            CareEvent("AI health check: yellow leaves", "Today 7:12 AM", CareEventType.Check),
            CareEvent("Watered", "Today 7:10 AM", CareEventType.Water),
            CareEvent("Fed with compost", "Sunday", CareEventType.Feed),
            CareEvent("Added to Bed 2", "3 Nov", CareEventType.Added),
        ),
    )

    /** Every plant the fake data can open, with simple care details for the ones not drawn in full. */
    val plants: List<Plant> = listOf(hibiscus) + listOf(
        simple("money", "Money plant", PlantKind.Money, "nursery", "Bed 3", 2, Sunlight.HalfShade, 86),
        simple("tulsi", "Tulsi", PlantKind.Tulsi, "terrace", "Terrace pots", 1, Sunlight.FullSun, 90),
        simple("fern", "Boston fern", PlantKind.Fern, "fence", "Back fence", 2, Sunlight.Shade, 74),
        simple("rose", "Desi rose", PlantKind.Rose, "roses", "Rose bed", 2, Sunlight.FullSun, 70),
        simple("rosebed", "Rose bed", PlantKind.Rose, "roses", "Rose bed", 2, Sunlight.FullSun, 95),
        simple("herbs", "Kitchen herbs", PlantKind.Herbs, "herbs", "Kitchen herbs", 1, Sunlight.HalfShade, 90),
        simple("aloe", "Aloe vera", PlantKind.Herbs, "terrace", "Terrace pots", 7, Sunlight.FullSun, 96),
        simple("curry", "Curry leaf", PlantKind.Herbs, "herbs", "Kitchen herbs", 2, Sunlight.FullSun, 92),
        simple("snake", "Snake plant", PlantKind.Money, "nursery", "Nursery", 10, Sunlight.Shade, 94),
        simple("jasmine", "Jasmine", PlantKind.Jasmine, "front", "Front garden", 2, Sunlight.FullSun, 93),
    )

    @Suppress("LongParameterList") // A one-line row per sample plant reads better than a builder.
    private fun simple(
        id: String,
        name: String,
        kind: PlantKind,
        bedId: String,
        bedName: String,
        waterEveryDays: Int,
        sunlight: Sunlight,
        health: Int,
    ) = Plant(
        id = id,
        name = name,
        kind = kind,
        bedId = bedId,
        bedName = bedName,
        place = "home garden",
        lastCare = "watered yesterday",
        waterEveryDays = waterEveryDays,
        sunlight = sunlight,
        healthPercent = health,
        history = listOf(
            CareEvent("Watered", "Yesterday 7:00 AM", CareEventType.Water),
            CareEvent("Added to $bedName", "3 Nov", CareEventType.Added),
        ),
    )
}
