package com.bageecha.feature.garden.domain

import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.feature.garden.domain.model.BedWithPlants
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.garden.domain.model.GardenStats
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import kotlinx.coroutines.flow.Flow

/** The signed-in owner's garden: beds, plants and today's care list. Empty while signed out. */
interface GardenRepository {
    fun observeTodayTasks(): Flow<List<CareTask>>

    fun observeBeds(): Flow<List<Bed>>

    fun observeStats(): Flow<GardenStats>

    /** Every plant, sorted by name. */
    fun observePlants(): Flow<List<Plant>>

    fun observePlant(plantId: String): Flow<Plant?>

    fun observeBed(bedId: String): Flow<BedWithPlants?>

    /** Records the job as done now, with a line in the plant's history. */
    suspend fun markDone(task: CareTask)

    /** Takes back a job marked done today. */
    suspend fun undo(task: CareTask)

    /** Saves a new plant, creating its bed when no bed has that name yet. */
    suspend fun addPlant(newPlant: NewPlant): Plant

    /** Removes the plant and its care history. Its bed stays, even when it is left empty. */
    suspend fun deletePlant(plantId: String)
}

/** What the Add a plant form collects. */
data class NewPlant(
    val name: String,
    val kind: PlantKind,
    val bedName: String,
    val sunlight: Sunlight,
    val waterEveryDays: Int,
    val feedEveryDays: Int? = null,
    /** How healthy the AI found it from the Add plant photo, or null when it hasn't looked. */
    val healthPercent: Int? = null,
    /** What the AI found wrong in that photo, if anything. */
    val issue: String? = null,
)
