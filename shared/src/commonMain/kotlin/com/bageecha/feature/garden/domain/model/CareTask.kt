package com.bageecha.feature.garden.domain.model

import kotlin.time.Instant

/** The kinds of jobs on today's list. */
enum class CareAction { Water, Check, Feed }

/** One job on today's list, for one plant. */
data class CareTask(
    val plantId: String,
    val plantName: String,
    val bedName: String,
    val kind: PlantKind,
    val action: CareAction,
    /** How many days late the job is: 0 when it is due today. */
    val daysLate: Int = 0,
    /** When it was done today, or null while it is still open. */
    val doneAt: Instant? = null,
    val issue: String? = null,
    /** The plant's own photo, or null to show its drawing. */
    val photo: PlantPhoto? = null,
) {
    val id: String get() = "$plantId-${action.name}"
    val isDone: Boolean get() = doneAt != null
}
