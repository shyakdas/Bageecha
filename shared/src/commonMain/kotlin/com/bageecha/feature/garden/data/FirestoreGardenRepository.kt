package com.bageecha.feature.garden.data

import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.OwnerPaths
import com.bageecha.core.data.decode
import com.bageecha.core.data.enumOrDefault
import com.bageecha.core.data.perOwner
import com.bageecha.core.data.toFields
import com.bageecha.core.data.uid
import com.bageecha.core.time.localDate
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.garden.domain.CareSchedule
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.NewPlant
import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.feature.garden.domain.model.BedWithPlants
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.garden.domain.model.GardenStats
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.time.Clock

/**
 * The owner's garden in Firestore, under `users/{uid}`: beds, plants and each plant's care history.
 * Firestore's copy on the phone makes every screen work offline; changes reach the cloud later.
 */
class FirestoreGardenRepository(
    private val store: DocumentStore,
    private val auth: AuthRepository,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : GardenRepository {
    private data class Garden(val beds: List<StoredBed>, val plants: List<Plant>) {
        companion object {
            val Empty = Garden(emptyList(), emptyList())
        }
    }

    private val garden: Flow<Garden> get() = auth.perOwner(Garden.Empty) { uid ->
        combine(
            store.observeCollection(OwnerPaths.beds(uid)),
            store.observeCollection(OwnerPaths.plants(uid)),
        ) { bedDocs, plantDocs ->
            val beds = bedDocs.map { StoredBed(it.id, it.decode<BedDocument>()) }
            val names = beds.associate { it.id to it.document.name }
            val plants = plantDocs.map { doc ->
                val plant = doc.decode<PlantDocument>()
                plant.toPlant(doc.id, bedName = names[plant.bedId].orEmpty())
            }
            Garden(beds, plants.sortedBy { it.name.lowercase() })
        }
    }

    override fun observeTodayTasks(): Flow<List<CareTask>> = garden.map { tasksFor(it.plants, clock, timeZone) }

    override fun observeBeds(): Flow<List<Bed>> = garden.map { garden ->
        val open = tasksFor(garden.plants, clock, timeZone).openPlantIds()
        garden.beds
            .map { stored -> summarise(stored, garden.plants, open) }
            .sortedBy { it.name.lowercase() }
    }

    override fun observeStats(): Flow<GardenStats> = garden.map { garden ->
        GardenStats(
            plants = garden.plants.size,
            beds = garden.beds.size,
            needCare = tasksFor(garden.plants, clock, timeZone).openPlantIds().size,
        )
    }

    override fun observeBed(bedId: String): Flow<BedWithPlants?> = garden.map { garden ->
        garden.beds.firstOrNull { it.id == bedId }?.let { stored ->
            val plants = garden.plants.filter { it.bedId == bedId }
            BedWithPlants(summarise(stored, plants, tasksFor(plants, clock, timeZone).openPlantIds()), plants)
        }
    }

    override fun observePlants(): Flow<List<Plant>> = garden.map { it.plants }

    override fun observePlant(plantId: String): Flow<Plant?> = auth.perOwner<Plant?>(null) { uid ->
        combine(
            store.observeDocument(OwnerPaths.plant(uid, plantId)),
            store.observeCollection(OwnerPaths.events(uid, plantId)),
            store.observeCollection(OwnerPaths.beds(uid)),
        ) { plantDoc, eventDocs, bedDocs ->
            plantDoc?.let { doc ->
                val plant = doc.decode<PlantDocument>()
                val bedName = bedDocs.firstOrNull { it.id == plant.bedId }?.decode<BedDocument>()?.name.orEmpty()
                val history = eventDocs
                    .map { it.decode<EventDocument>().toEvent(it.id) }
                    .sortedByDescending { it.at }
                    .take(HISTORY_LIMIT)
                plant.toPlant(doc.id, bedName, history)
            }
        }
    }

    override suspend fun markDone(task: CareTask) {
        val uid = auth.uid ?: return
        val path = OwnerPaths.plant(uid, task.plantId)
        val current = store.observeDocument(path).first()?.decode<PlantDocument>() ?: return
        val now = clock.now()
        store.merge(
            path,
            buildJsonObject {
                put(PlantDocument.lastField(task.action), JsonPrimitive(now.toEpochMilliseconds()))
                put(PlantDocument.previousField(task.action), JsonPrimitive(current.last(task.action)))
            },
        )
        store.merge(
            OwnerPaths.event(uid, task.plantId, eventId(task, now.localDate(timeZone).toString())),
            EventDocument(type = task.action.eventType.name, at = now.toEpochMilliseconds()).toFields(),
        )
    }

    override suspend fun undo(task: CareTask) {
        val uid = auth.uid
        val doneAt = task.doneAt
        if (uid == null || doneAt == null) return
        val path = OwnerPaths.plant(uid, task.plantId)
        val current = store.observeDocument(path).first()?.decode<PlantDocument>() ?: return
        store.merge(
            path,
            buildJsonObject {
                put(PlantDocument.lastField(task.action), JsonPrimitive(current.previous(task.action)))
                put(PlantDocument.previousField(task.action), JsonNull)
            },
        )
        store.delete(OwnerPaths.event(uid, task.plantId, eventId(task, doneAt.localDate(timeZone).toString())))
    }

    override suspend fun deletePlant(plantId: String) {
        val uid = auth.uid ?: return
        val bedId = store.observeDocument(OwnerPaths.plant(uid, plantId)).first()?.decode<PlantDocument>()?.bedId
        store.deletePlantWithHistory(uid, plantId)
        // A bed only exists to hold plants, so the last plant takes its empty bed with it.
        if (bedId != null) {
            val plants = store.observeCollection(OwnerPaths.plants(uid)).first()
            if (plants.none { it.decode<PlantDocument>().bedId == bedId }) store.delete(OwnerPaths.bed(uid, bedId))
        }
    }

    override suspend fun addPlant(newPlant: NewPlant): Plant {
        val uid = checkNotNull(auth.uid) { "Sign in before adding plants" }
        val now = clock.now().toEpochMilliseconds()
        val bedName = newPlant.bedName.trim()
        val existingBed = store.observeCollection(OwnerPaths.beds(uid)).first()
            .firstOrNull { it.decode<BedDocument>().name.equals(bedName, ignoreCase = true) }
        val bedId = existingBed?.id ?: store.newId().also { id ->
            store.merge(OwnerPaths.bed(uid, id), BedDocument(bedName, newPlant.kind.name, now).toFields())
        }
        val plantId = store.newId()
        val document = PlantDocument(
            name = newPlant.name.trim(),
            kind = newPlant.kind.name,
            bedId = bedId,
            sunlight = newPlant.sunlight.name,
            waterEveryDays = newPlant.waterEveryDays,
            feedEveryDays = newPlant.feedEveryDays?.takeIf { it > 0 },
            addedAt = now,
            healthPercent = newPlant.healthPercent,
            issue = newPlant.issue?.takeIf { newPlant.healthPercent != null },
        )
        store.merge(OwnerPaths.plant(uid, plantId), document.toFields())
        store.merge(
            OwnerPaths.event(uid, plantId, ADDED_EVENT_ID),
            EventDocument(type = CareEventType.Added.name, at = now, detail = bedName).toFields(),
        )
        val storedBedName = existingBed?.decode<BedDocument>()?.name ?: bedName
        return document.toPlant(plantId, storedBedName)
    }

    private companion object {
        const val ADDED_EVENT_ID = "added"
        const val HISTORY_LIMIT = 50
    }
}

private data class StoredBed(val id: String, val document: BedDocument)

private fun summarise(stored: StoredBed, plants: List<Plant>, open: Set<String>): Bed = CareSchedule.summarise(
    bed = Bed(
        id = stored.id,
        name = stored.document.name,
        kind = enumOrDefault(stored.document.kind, PlantKind.Money),
        plantCount = 0,
        needCare = 0,
        healthPercent = null,
    ),
    plants = plants.filter { it.bedId == stored.id },
    openPlantIds = open,
)

/** One history line per job per day, so undo knows which line to take back. */
private fun tasksFor(plants: List<Plant>, clock: Clock, timeZone: TimeZone): List<CareTask> =
    CareSchedule.tasksFor(plants, clock.now().localDate(timeZone), timeZone)

private fun eventId(task: CareTask, day: String) = "${task.action.name.lowercase()}-$day"

private fun List<CareTask>.openPlantIds(): Set<String> = filterNot { it.isDone }.mapTo(mutableSetOf()) { it.plantId }
