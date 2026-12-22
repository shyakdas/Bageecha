package com.bageecha.feature.garden.domain.model

import kotlin.time.Instant

/** How much sun a plant gets where it stands. */
enum class Sunlight { FullSun, HalfShade, Shade, Morning }

/**
 * Whether the AI still has to name a plant saved on Add plant before it had named it from its photo:
 * not at all ([None]), waiting its turn ([Pending]), or the AI couldn't name it ([Failed]), so the owner does.
 */
enum class NamingState { None, Pending, Failed }

/** One plant (or a group cared for together, such as a herb tray) in the owner's garden. */
data class Plant(
    val id: String,
    val name: String,
    val kind: PlantKind,
    val bedId: String,
    val bedName: String,
    val sunlight: Sunlight,
    val waterEveryDays: Int,
    /** Days between feeds, or null when the owner doesn't feed it on a schedule. */
    val feedEveryDays: Int? = null,
    val addedAt: Instant,
    val lastWateredAt: Instant? = null,
    val lastFedAt: Instant? = null,
    val lastCheckedAt: Instant? = null,
    /** From the last health check, or null when it has never been checked. */
    val healthPercent: Int? = null,
    /** What the last health check found wrong, if anything. */
    val issue: String? = null,
    val sticker: String? = null,
    val diagnosis: Diagnosis? = null,
    val history: List<CareEvent> = emptyList(),
    /** While not [NamingState.None], [name] is only a placeholder such as "New plant 3". */
    val namingState: NamingState = NamingState.None,
)

/** What a health check found, with the steps that fix it. */
data class Diagnosis(
    val title: String,
    val steps: List<String>,
    val confidencePercent: Int,
)

/** A line in a plant's care history. */
data class CareEvent(
    val id: String,
    val type: CareEventType,
    val at: Instant,
    /** The bed for [CareEventType.Added], the words for a note or check. */
    val detail: String? = null,
)

enum class CareEventType { Note, Check, Water, Feed, Added }
