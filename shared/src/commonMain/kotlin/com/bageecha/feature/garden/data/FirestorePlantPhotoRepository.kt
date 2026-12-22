package com.bageecha.feature.garden.data

import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.OwnerPaths
import com.bageecha.core.data.decode
import com.bageecha.core.data.perOwner
import com.bageecha.core.data.toFields
import com.bageecha.core.data.uid
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.garden.domain.PlantPhotoRepository
import com.bageecha.feature.garden.domain.model.PlantPhoto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/**
 * Plant photos in Firestore, one document each at `users/{uid}/plantPhotos/{plantId}` with the JPEG
 * base64 in `jpeg` and the time it was set in `updatedAt`. The plant's own document never holds it,
 * so the garden's lists don't read hundreds of photos on every change.
 */
class FirestorePlantPhotoRepository(
    private val store: DocumentStore,
    private val auth: AuthRepository,
    private val clock: Clock = Clock.System,
) : PlantPhotoRepository {
    override fun observePhoto(plantId: String): Flow<PlantPhoto?> = auth.perOwner<PlantPhoto?>(null) { uid ->
        store.observeDocument(OwnerPaths.plantPhoto(uid, plantId))
            .map { doc -> doc?.decode<PlantPhotoDocument>()?.jpeg?.takeIf { it.isNotEmpty() }?.let(::PlantPhoto) }
    }.distinctUntilChanged()

    override suspend fun setPhoto(plantId: String, photo: PlantPhoto) {
        val uid = auth.uid ?: return
        if (plantExists(uid, plantId)) write(uid, plantId, photo)
    }

    override suspend fun setPhotoIfMissing(plantId: String, photo: PlantPhoto): Boolean {
        val uid = auth.uid ?: return false
        val missing = plantExists(uid, plantId) && observePhoto(plantId).first() == null
        if (missing) write(uid, plantId, photo)
        return missing
    }

    override suspend fun removePhoto(plantId: String) {
        val uid = auth.uid ?: return
        store.delete(OwnerPaths.plantPhoto(uid, plantId))
    }

    private suspend fun plantExists(uid: String, plantId: String): Boolean =
        store.observeDocument(OwnerPaths.plant(uid, plantId)).first() != null

    private fun write(uid: String, plantId: String, photo: PlantPhoto) = store.merge(
        OwnerPaths.plantPhoto(uid, plantId),
        PlantPhotoDocument(jpeg = photo.base64, updatedAt = clock.now().toEpochMilliseconds()).toFields(),
    )
}
