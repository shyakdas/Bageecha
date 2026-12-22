package com.bageecha.feature.garden.domain

import com.bageecha.feature.garden.domain.model.PlantPhoto

/**
 * The plant's own photo, kept small in its document so it shows on all the owner's phones and goes
 * when the plant is deleted. Nothing is written for a plant that doesn't exist (any more).
 */
interface PlantPhotoEditor {
    /** Makes [photo] the plant's photo, in place of any earlier one. */
    suspend fun setPhoto(plantId: String, photo: PlantPhoto)

    /** Makes [photo] the plant's photo only when it has none yet. Returns whether it was kept. */
    suspend fun setPhotoIfMissing(plantId: String, photo: PlantPhoto): Boolean

    /** Takes the photo off the plant, which then shows its drawing again. */
    suspend fun removePhoto(plantId: String)
}
