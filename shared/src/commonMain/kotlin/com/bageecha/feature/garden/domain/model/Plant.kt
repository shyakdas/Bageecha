package com.bageecha.feature.garden.domain.model

/** How much sun a plant gets where it stands. */
enum class Sunlight { FullSun, HalfShade, Shade, Morning }

/** One plant (or a group cared for together, such as a herb tray) in the owner's garden. */
data class Plant(
    val id: String,
    val name: String,
    val kind: PlantKind,
    val bedId: String,
    val bedName: String,
    val place: String,
    val lastCare: String,
    val waterEveryDays: Int,
    val sunlight: Sunlight,
    val healthPercent: Int,
    val sticker: String? = null,
    val diagnosis: Diagnosis? = null,
    val history: List<CareEvent> = emptyList(),
)

/** What a health check found, with the steps that fix it. */
data class Diagnosis(
    val title: String,
    val steps: List<String>,
    val confidencePercent: Int,
)

/** A line in a plant's care history. */
data class CareEvent(
    val title: String,
    val time: String,
    val type: CareEventType,
)

enum class CareEventType { Note, Check, Water, Feed, Added }
