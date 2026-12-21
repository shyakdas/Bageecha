package com.bageecha.feature.garden.domain.model

/** A bed, a row of pots or any area of the garden the owner looks after as one group. */
data class Bed(
    val id: String,
    val name: String,
    val kind: PlantKind,
    val plantCount: Int,
    val needCare: Int,
    val healthPercent: Int,
    val featuredPlantId: String,
)

/** Totals shown at the top of My garden. */
data class GardenStats(
    val plants: Int,
    val beds: Int,
    val needCare: Int,
)
