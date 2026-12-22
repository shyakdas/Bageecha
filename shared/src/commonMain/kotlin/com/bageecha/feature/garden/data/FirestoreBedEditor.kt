package com.bageecha.feature.garden.data

import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.OwnerPaths
import com.bageecha.core.data.decode
import com.bageecha.core.data.uid
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.garden.domain.BedEditor
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/** Bed changes in Firestore, under `users/{uid}/beds`. */
class FirestoreBedEditor(
    private val store: DocumentStore,
    private val auth: AuthRepository,
) : BedEditor {
    override suspend fun rename(bedId: String, name: String) {
        val uid = auth.uid ?: return
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        store.merge(OwnerPaths.bed(uid, bedId), buildJsonObject { put("name", JsonPrimitive(trimmed)) })
    }

    override suspend fun delete(bedId: String) {
        val uid = auth.uid ?: return
        store.observeCollection(OwnerPaths.plants(uid)).first()
            .filter { it.decode<PlantDocument>().bedId == bedId }
            .forEach { store.deletePlantWithHistory(uid, it.id) }
        store.delete(OwnerPaths.bed(uid, bedId))
    }
}

/**
 * Deletes a plant with its care history and its photo. Firestore doesn't delete a subcollection with
 * its document, and the photo lives in a document of its own.
 */
internal suspend fun DocumentStore.deletePlantWithHistory(uid: String, plantId: String) {
    observeCollection(OwnerPaths.events(uid, plantId)).first().forEach { delete(OwnerPaths.event(uid, plantId, it.id)) }
    delete(OwnerPaths.plantPhoto(uid, plantId))
    delete(OwnerPaths.plant(uid, plantId))
}
