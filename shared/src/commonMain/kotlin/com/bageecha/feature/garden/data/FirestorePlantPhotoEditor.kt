package com.bageecha.feature.garden.data

import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.OwnerPaths
import com.bageecha.core.data.decode
import com.bageecha.core.data.uid
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.garden.domain.PlantPhotoEditor
import com.bageecha.feature.garden.domain.model.PlantPhoto
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/** The plant's photo, base64 in the `photo` field of `users/{uid}/plants/{plantId}`. */
class FirestorePlantPhotoEditor(
    private val store: DocumentStore,
    private val auth: AuthRepository,
) : PlantPhotoEditor {
    override suspend fun setPhoto(plantId: String, photo: PlantPhoto) {
        val path = existingPlant(plantId)?.first ?: return
        write(path, JsonPrimitive(photo.base64))
    }

    override suspend fun setPhotoIfMissing(plantId: String, photo: PlantPhoto): Boolean {
        val (path, plant) = existingPlant(plantId) ?: return false
        val missing = plant.photo.isNullOrEmpty()
        if (missing) write(path, JsonPrimitive(photo.base64))
        return missing
    }

    override suspend fun removePhoto(plantId: String) {
        val path = existingPlant(plantId)?.first ?: return
        write(path, JsonNull)
    }

    /** The plant's path and document, or null when signed out or the plant is gone. */
    private suspend fun existingPlant(plantId: String): Pair<String, PlantDocument>? {
        val uid = auth.uid ?: return null
        val path = OwnerPaths.plant(uid, plantId)
        return store.observeDocument(path).first()?.let { path to it.decode<PlantDocument>() }
    }

    private fun write(path: String, value: JsonElement) =
        store.merge(path, buildJsonObject { put(PlantDocument.PHOTO_FIELD, value) })
}
