package com.bageecha.feature.garden.data

import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.NewPlant
import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.feature.garden.domain.model.CareEvent
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.garden.domain.model.GardenStats
import com.bageecha.feature.garden.domain.model.Plant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory garden for the UI build. Changes last until the app is closed. */
class FakeGardenRepository(
    tasks: List<CareTask> = SampleGarden.tasks,
    beds: List<Bed> = SampleGarden.beds,
    plants: List<Plant> = SampleGarden.plants,
) : GardenRepository {
    private val tasks = MutableStateFlow(tasks)
    private val beds = MutableStateFlow(beds)
    private val plants = MutableStateFlow(plants)

    override fun observeTodayTasks(): Flow<List<CareTask>> = tasks.asStateFlow()

    override fun observeBeds(): Flow<List<Bed>> = beds.asStateFlow()

    override fun observeStats(): Flow<GardenStats> = beds.map { all ->
        GardenStats(
            plants = all.sumOf { it.plantCount },
            beds = all.size,
            needCare = all.sumOf { it.needCare },
        )
    }

    override fun observePlant(plantId: String): Flow<Plant?> = plants.map { all ->
        all.firstOrNull { it.id == plantId }
    }

    override suspend fun setTaskDone(taskId: String, done: Boolean) {
        tasks.update { all -> all.map { if (it.id == taskId) it.copy(isDone = done) else it } }
    }

    override suspend fun addPlant(newPlant: NewPlant): Plant {
        val bed = beds.value.firstOrNull { it.name == newPlant.bedName }
        val plant = Plant(
            id = "plant-${plants.value.size + 1}",
            name = newPlant.name,
            kind = newPlant.kind,
            bedId = bed?.id.orEmpty(),
            bedName = newPlant.bedName,
            place = "home garden",
            lastCare = "added today",
            waterEveryDays = newPlant.waterEveryDays,
            sunlight = newPlant.sunlight,
            healthPercent = NEW_PLANT_HEALTH,
            history = listOf(CareEvent("Added to ${newPlant.bedName}", "Today", CareEventType.Added)),
        )
        plants.update { it + plant }
        if (bed != null) {
            beds.update { all -> all.map { if (it.id == bed.id) it.copy(plantCount = it.plantCount + 1) else it } }
        }
        return plant
    }

    private companion object {
        const val NEW_PLANT_HEALTH = 100
    }
}
