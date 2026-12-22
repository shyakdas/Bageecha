package com.bageecha.feature.garden.domain

/** Renames or removes a bed (a group of plants, like the balcony pots or a front-garden patch). */
interface BedEditor {
    suspend fun rename(bedId: String, name: String)

    /** Removes the bed and every plant in it, with their care history. */
    suspend fun delete(bedId: String)
}
