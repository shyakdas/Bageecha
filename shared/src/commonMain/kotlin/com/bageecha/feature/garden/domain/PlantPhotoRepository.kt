package com.bageecha.feature.garden.domain

import com.bageecha.feature.garden.domain.model.PlantPhoto
import kotlinx.coroutines.flow.Flow

/**
 * Each plant's own photo, kept small in a document of its own (not in the plant's), so lists of
 * hundreds of plants stay light and a photo is only read where it is drawn. It shows on all the
 * owner's phones and goes when the plant is deleted. Nothing is written for a plant that doesn't
 * exist (any more).
 */
interface PlantPhotoRepository {
    /** The plant's photo, again each time it changes; null while it has none (or nobody is signed in). */
    fun observePhoto(plantId: String): Flow<PlantPhoto?>

    /** Makes [photo] the plant's photo, in place of any earlier one. */
    suspend fun setPhoto(plantId: String, photo: PlantPhoto)

    /** Makes [photo] the plant's photo only when it has none yet. Returns whether it was kept. */
    suspend fun setPhotoIfMissing(plantId: String, photo: PlantPhoto): Boolean

    /** Takes the photo off the plant, which then shows its drawing again. */
    suspend fun removePhoto(plantId: String)
}
