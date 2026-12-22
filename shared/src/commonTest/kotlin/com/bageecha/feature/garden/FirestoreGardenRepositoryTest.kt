package com.bageecha.feature.garden

import com.bageecha.core.data.OwnerPaths
import com.bageecha.feature.garden.domain.NewPlant
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FirestoreGardenRepositoryTest {
    private val store = InMemoryDocumentStore()
    private val auth = TestAuthRepository()
    private val garden = testGarden(store, auth)

    private fun newPlant(name: String, bed: String) =
        NewPlant(name, PlantKind.Rose, bed, Sunlight.FullSun, waterEveryDays = 2, feedEveryDays = 14)

    @Test
    fun addingAPlantMakesItsBedOnceAndWritesUnderTheOwner() = runTest {
        val first = garden.addPlant(newPlant("Rose 1", "Rose bed"))
        garden.addPlant(newPlant("Rose 2", " rose BED "))

        val beds = garden.observeBeds().first()
        assertEquals(listOf("Rose bed"), beds.map { it.name })
        assertEquals(2, beds.single().plantCount)
        assertNotNull(store.document(OwnerPaths.plant(TestAuthRepository.Asha.uid, first.id)))
        val plant = assertNotNull(garden.observePlant(first.id).first())
        assertEquals(listOf(CareEventType.Added), plant.history.map { it.type })
    }

    @Test
    fun undoPutsTheEarlierTimeBackAndRemovesTheHistoryLine() = runTest {
        store.seedSmallGarden()
        val before = assertNotNull(garden.observePlant("money").first()).lastWateredAt
        val task = garden.observeTodayTasks().first().first { it.plantId == "money" && it.action == CareAction.Water }

        garden.markDone(task)
        val done = garden.observeTodayTasks().first().first { it.id == task.id }
        assertTrue(done.isDone)
        assertEquals(1, garden.observePlant("money").first()?.history?.size)

        garden.undo(done)
        val plant = assertNotNull(garden.observePlant("money").first())
        assertEquals(before, plant.lastWateredAt)
        assertTrue(plant.history.isEmpty())
    }

    @Test
    fun eachOwnerSeesOnlyTheirOwnGarden() = runTest {
        store.seedSmallGarden()
        auth.owner.value = TestAuthRepository.Asha.copy(uid = "someone-else")
        assertTrue(garden.observeBeds().first().isEmpty())
        assertNull(garden.observePlant("money").first())

        auth.owner.value = null
        assertEquals(0, garden.observeStats().first().plants)
    }
}
