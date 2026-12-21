package com.bageecha.feature.garden.domain

import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.garden.domain.model.GardenStats
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import kotlinx.coroutines.flow.Flow

/** The owner's garden: beds, plants and today's care list. The backend will implement this later. */
interface GardenRepository {
    fun observeTodayTasks(): Flow<List<CareTask>>

    fun observeBeds(): Flow<List<Bed>>

    fun observeStats(): Flow<GardenStats>

    fun observePlant(plantId: String): Flow<Plant?>

    suspend fun setTaskDone(taskId: String, done: Boolean)

    suspend fun addPlant(newPlant: NewPlant): Plant
}

/** What the Add a plant form collects. */
data class NewPlant(
    val name: String,
    val kind: PlantKind,
    val bedName: String,
    val sunlight: Sunlight,
    val waterEveryDays: Int,
)
