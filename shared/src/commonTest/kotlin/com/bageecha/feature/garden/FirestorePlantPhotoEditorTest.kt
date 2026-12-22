package com.bageecha.feature.garden

import com.bageecha.core.data.OwnerPaths
import com.bageecha.feature.garden.data.FirestorePlantPhotoEditor
import com.bageecha.feature.garden.domain.NewPlant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FirestorePlantPhotoEditorTest {
    private val store = InMemoryDocumentStore().apply { seedSmallGarden() }
    private val auth = TestAuthRepository()
    private val garden = testGarden(store, auth)
    private val photos = FirestorePlantPhotoEditor(store, auth)
    private val leaves = PlantPhoto.of(byteArrayOf(1, 2, 3))
    private val flowers = PlantPhoto.of(byteArrayOf(4, 5, 6))

    @Test
    fun aPhotoIsKeptWithThePlantAndShowsInBedsAndOnToday() = runTest {
        photos.setPhoto("money", leaves)

        val plant = assertNotNull(garden.observePlant("money").first())
        assertEquals(leaves, plant.photo)
        assertContentEquals(byteArrayOf(1, 2, 3), plant.photo?.jpeg)
        assertEquals(leaves, garden.observeBeds().first().single { it.name == "Terrace pots" }.photo)
        assertNull(garden.observeBeds().first().single { it.name == "Front garden" }.photo)
        assertEquals(leaves, garden.observeTodayTasks().first().first { it.plantId == "money" }.photo)
    }

    @Test
    fun aNewPhotoTakesTheOldOnesPlaceAndCanBeRemoved() = runTest {
        photos.setPhoto("tulsi", leaves)
        photos.setPhoto("tulsi", flowers)
        assertEquals(flowers, garden.observePlant("tulsi").first()?.photo)

        photos.removePhoto("tulsi")
        val plant = assertNotNull(garden.observePlant("tulsi").first())
        assertNull(plant.photo)
        assertEquals("Tulsi", plant.name)
    }

    @Test
    fun onlyAPlantWithoutAPhotoGetsOneIfMissing() = runTest {
        assertTrue(photos.setPhotoIfMissing("rose", leaves))
        assertFalse(photos.setPhotoIfMissing("rose", flowers))
        assertEquals(leaves, garden.observePlant("rose").first()?.photo)
    }

    @Test
    fun nothingIsWrittenForAPlantThatIsGone() = runTest {
        photos.setPhoto("gone", leaves)
        assertFalse(photos.setPhotoIfMissing("gone", leaves))
        assertNull(store.document(OwnerPaths.plant(TestAuthRepository.Asha.uid, "gone")))
    }

    @Test
    fun thePhotoGoesWithThePlant() = runTest {
        photos.setPhoto("rose", leaves)
        garden.deletePlant("rose")
        assertNull(store.document(OwnerPaths.plant(TestAuthRepository.Asha.uid, "rose")))
        assertTrue(garden.observePlants().first().none { it.photo == leaves })
    }

    @Test
    fun aNewPlantIsSavedWithItsPhoto() = runTest {
        val added = garden.addPlant(
            NewPlant("Mogra", PlantKind.Jasmine, "Front garden", Sunlight.FullSun, waterEveryDays = 2, photo = flowers),
        )
        assertEquals(flowers, added.photo)
        assertEquals(flowers, garden.observePlant(added.id).first()?.photo)
    }
}
