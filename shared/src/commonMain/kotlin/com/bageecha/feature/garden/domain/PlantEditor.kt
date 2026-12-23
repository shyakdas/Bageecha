package com.bageecha.feature.garden.domain

import com.bageecha.feature.garden.domain.model.PlantCare
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/**
 * A plant still waiting for the AI to name it from its photo, with the placeholder name it has now
 * and the [care] it was saved with (kept where the AI says nothing); with [keepName], the owner named
 * it and the AI only fills in its kind and care.
 */
data class PlantToName(
    val id: String,
    val name: String,
    val addedAt: Instant,
    val keepName: Boolean = false,
    val care: PlantCare = PlantCare(name),
)

/**
 * Changes to one plant after it is added: a new name by hand, and the background naming of plants
 * saved on Add plant before the AI had answered. Nothing is written for a plant that doesn't exist (any more).
 */
interface PlantEditor {
    /** Names the plant by hand. It stops waiting for the AI, which then leaves it alone. */
    suspend fun rename(plantId: String, name: String)

    /** The plants waiting for the AI to name them, in the order they were added; empty while signed out. */
    fun observeWaitingForName(): Flow<List<PlantToName>>

    /**
     * Puts the plant in the queue for the AI to name from its photo; with [keepName] (the owner named
     * it), the AI only fills in its kind and care.
     */
    suspend fun markWaitingForName(plantId: String, keepName: Boolean = false)

    /**
     * The AI's answer for a waiting plant: its name and care, and its [health] when the AI judged it
     * from the same photo. The name stays as it is when the owner
     * named the plant, or when it is no longer called [nameWhenAsked] (they changed it meanwhile).
     */
    suspend fun finishNaming(plantId: String, care: PlantCare, nameWhenAsked: String, health: PlantHealth? = null)

    /**
     * The AI couldn't name the waiting plant (no plant in the photo, or it kept failing); the owner
     * names it. One the owner already named just stops waiting, with the care it has.
     */
    suspend fun markNamingFailed(plantId: String)

    /** What a look at a photo of the plant found: the plant page's Health tile shows it. */
    suspend fun recordHealth(plantId: String, health: PlantHealth)
}

/** How healthy a plant looked in a photo, 1 to 100, and what looked wrong, if anything. */
data class PlantHealth(
    val percent: Int,
    val issue: String? = null,
)
