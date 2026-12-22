package com.bageecha.feature.garden.domain.model

/** A bed, a row of pots or any area of the garden the owner looks after as one group. */
data class Bed(
    val id: String,
    val name: String,
    val kind: PlantKind,
    val plantCount: Int,
    val needCare: Int,
    /** The average of the plants' last health checks, or null when none has been checked. */
    val healthPercent: Int?,
    /** The plant whose photo (when it has one) shows on the bed's card: its first plant by name. */
    val coverPlantId: String? = null,
)

/** Totals shown at the top of My garden. */
data class GardenStats(
    val plants: Int,
    val beds: Int,
    val needCare: Int,
)

/** A bed with its plants, for the bed screen. */
data class BedWithPlants(
    val bed: Bed,
    val plants: List<Plant>,
)
