package com.bageecha.feature.garden.data

import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.OwnerPaths
import com.bageecha.core.data.decode
import com.bageecha.core.data.perOwner
import com.bageecha.core.data.uid
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.garden.domain.PlantEditor
import com.bageecha.feature.garden.domain.PlantHealth
import com.bageecha.feature.garden.domain.PlantToName
import com.bageecha.feature.garden.domain.model.CareRanges
import com.bageecha.feature.garden.domain.model.PlantCare
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/** Plant changes in Firestore, under `users/{uid}/plants`; the waiting mark is the plant's `naming` field. */
class FirestorePlantEditor(
    private val store: DocumentStore,
    private val auth: AuthRepository,
) : PlantEditor {
    override suspend fun rename(plantId: String, name: String) {
        val trimmed = name.trim().take(CareRanges.MAX_NAME_LENGTH)
        if (trimmed.isEmpty()) return
        val (uid, _) = current(plantId) ?: return
        store.merge(
            OwnerPaths.plant(uid, plantId),
            buildJsonObject {
                put("name", JsonPrimitive(trimmed))
                put(PlantDocument.NAMING_FIELD, JsonNull)
            },
        )
    }

    override fun observeWaitingForName(): Flow<List<PlantToName>> = auth.perOwner(emptyList<PlantToName>()) { uid ->
        store.observeCollection(OwnerPaths.plants(uid)).map { docs ->
            docs.mapNotNull { doc ->
                val document = doc.decode<PlantDocument>()
                if (!document.isWaiting) return@mapNotNull null
                val plant = document.toPlant(doc.id, bedName = "")
                PlantToName(
                    id = doc.id,
                    name = plant.name,
                    addedAt = plant.addedAt,
                    keepName = document.naming == PlantDocument.NAMING_CARE,
                    care = PlantCare(
                        name = plant.name,
                        kind = plant.kind,
                        sunlight = plant.sunlight,
                        waterEveryDays = plant.waterEveryDays,
                        feedEveryDays = plant.feedEveryDays ?: 0,
                    ),
                )
            }.sortedWith(AddedOrder)
        }
    }.distinctUntilChanged()

    override suspend fun markWaitingForName(plantId: String, keepName: Boolean) {
        val (uid, _) = current(plantId) ?: return
        val mark = if (keepName) PlantDocument.NAMING_CARE else PlantDocument.NAMING_PENDING
        store.merge(OwnerPaths.plant(uid, plantId), naming(mark))
    }

    override suspend fun finishNaming(plantId: String, care: PlantCare, nameWhenAsked: String, health: PlantHealth?) {
        val (uid, plant) = current(plantId) ?: return
        if (!plant.isWaiting) return
        val name = care.name.trim().take(CareRanges.MAX_NAME_LENGTH)
        // The owner's own name stays; the kind and care the AI found go on either way.
        val ownersName = plant.naming == PlantDocument.NAMING_CARE || plant.name != nameWhenAsked
        val keepOwnersName = ownersName || name.isEmpty()
        store.merge(
            OwnerPaths.plant(uid, plantId),
            buildJsonObject {
                if (!keepOwnersName) put("name", JsonPrimitive(name))
                put("kind", JsonPrimitive(care.kind.name))
                put("sunlight", JsonPrimitive(care.sunlight.name))
                put("waterEveryDays", JsonPrimitive(care.waterEveryDays))
                put("feedEveryDays", if (care.feedEveryDays > 0) JsonPrimitive(care.feedEveryDays) else JsonNull)
                put(PlantDocument.NAMING_FIELD, JsonNull)
                // A check the owner ran since the plant was saved is newer than this first look.
                if (health != null && plant.healthPercent == null) putHealth(health)
            },
        )
    }

    override suspend fun markNamingFailed(plantId: String) {
        val (uid, plant) = current(plantId) ?: return
        val next = when (plant.naming) {
            PlantDocument.NAMING_PENDING -> PlantDocument.NAMING_FAILED
            PlantDocument.NAMING_CARE -> null
            else -> return
        }
        store.merge(OwnerPaths.plant(uid, plantId), naming(next))
    }

    override suspend fun recordHealth(plantId: String, health: PlantHealth) {
        val (uid, _) = current(plantId) ?: return
        store.merge(OwnerPaths.plant(uid, plantId), buildJsonObject { putHealth(health) })
    }

    /** The signed-in owner's id and the plant, or null when signed out or it doesn't exist. */
    private suspend fun current(plantId: String): Pair<String, PlantDocument>? {
        val uid = auth.uid ?: return null
        return store.observeDocument(OwnerPaths.plant(uid, plantId)).first()?.decode<PlantDocument>()?.let { uid to it }
    }

    private companion object {
        /** Oldest first; among plants added together, "New plant 2" before "New plant 10". */
        val AddedOrder = compareBy<PlantToName>({ it.addedAt }, { it.name.length }, { it.name })

        fun JsonObjectBuilder.putHealth(health: PlantHealth) {
            put(HEALTH_FIELD, JsonPrimitive(health.percent.coerceIn(1, MAX_PERCENT)))
            put(ISSUE_FIELD, health.issue?.trim()?.ifEmpty { null }?.let { JsonPrimitive(it) } ?: JsonNull)
        }

        const val HEALTH_FIELD = "healthPercent"
        const val ISSUE_FIELD = "issue"
        const val MAX_PERCENT = 100

        fun naming(value: String?): JsonObject = buildJsonObject {
            put(PlantDocument.NAMING_FIELD, if (value == null) JsonNull else JsonPrimitive(value))
        }
    }
}
