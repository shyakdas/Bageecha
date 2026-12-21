package com.bageecha.feature.garden.domain.model

/** The kinds of jobs on today's list. */
enum class CareAction { Water, Check, Feed }

/** One job on today's list, for one plant or bed. */
data class CareTask(
    val id: String,
    val plantId: String,
    val plantName: String,
    val detail: String,
    val kind: PlantKind,
    val action: CareAction,
    val issue: String? = null,
    val isDone: Boolean = false,
)
