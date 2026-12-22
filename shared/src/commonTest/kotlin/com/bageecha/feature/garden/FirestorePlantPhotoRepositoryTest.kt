package com.bageecha.feature.garden

import com.bageecha.core.data.OwnerPaths
import com.bageecha.feature.garden.data.FirestoreBedEditor
import com.bageecha.feature.garden.data.FirestorePlantPhotoRepository
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.testing.FixedClock
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FirestorePlantPhotoRepositoryTest {
    private val store = InMemoryDocumentStore().apply { seedSmallGarden() }
    private val auth = TestAuthRepository()
    private val garden = testGarden(store, auth)
    private val photos = FirestorePlantPhotoRepository(store, auth, FixedClock)
    private val leaves = PlantPhoto.of(byteArrayOf(1, 2, 3))
    private val flowers = PlantPhoto.of(byteArrayOf(4, 5, 6))
    private val uid = TestAuthRepository.Asha.uid

    @Test
    fun aPhotoIsKeptInItsOwnDocumentNotInThePlants() = runTest {
        photos.setPhoto("money", leaves)

        val stored = assertNotNull(store.document(OwnerPaths.plantPhoto(uid, "money")))
        assertEquals(leaves.base64, stored["jpeg"]?.jsonPrimitive?.content)
        assertEquals(FixedClock.now().toEpochMilliseconds(), stored["updatedAt"]?.jsonPrimitive?.long)
        assertNull(store.document(OwnerPaths.plant(uid, "money"))?.get("photo"))

        val photo = assertNotNull(photos.observePhoto("money").first())
        assertEquals(leaves, photo)
        assertContentEquals(byteArrayOf(1, 2, 3), photo.jpeg)
        assertNull(photos.observePhoto("tulsi").first())
    }

    @Test
    fun bedCardsShowTheirFirstPlantsPhoto() = runTest {
        val beds = garden.observeBeds().first()
        assertEquals("money", beds.single { it.name == "Terrace pots" }.coverPlantId)
        assertEquals("rose", beds.single { it.name == "Front garden" }.coverPlantId)
    }

    @Test
    fun aNewPhotoTakesTheOldOnesPlaceAndCanBeRemoved() = runTest {
        photos.setPhoto("tulsi", leaves)
        photos.setPhoto("tulsi", flowers)
        assertEquals(flowers, photos.observePhoto("tulsi").first())

        photos.removePhoto("tulsi")
        assertNull(photos.observePhoto("tulsi").first())
        assertNull(store.document(OwnerPaths.plantPhoto(uid, "tulsi")))
        assertEquals("Tulsi", garden.observePlant("tulsi").first()?.name)
    }

    @Test
    fun onlyAPlantWithoutAPhotoGetsOneIfMissing() = runTest {
        assertTrue(photos.setPhotoIfMissing("rose", leaves))
        assertFalse(photos.setPhotoIfMissing("rose", flowers))
        assertEquals(leaves, photos.observePhoto("rose").first())
    }

    @Test
    fun nothingIsWrittenForAPlantThatIsGone() = runTest {
        photos.setPhoto("gone", leaves)
        assertFalse(photos.setPhotoIfMissing("gone", leaves))
        assertNull(store.document(OwnerPaths.plantPhoto(uid, "gone")))
    }

    @Test
    fun signedOutThereIsNoPhotoAndNothingIsWritten() = runTest {
        photos.setPhoto("rose", leaves)
        auth.owner.value = null
        assertNull(photos.observePhoto("rose").first())
        photos.setPhoto("money", flowers)
        assertNull(store.document(OwnerPaths.plantPhoto(uid, "money")))
    }

    @Test
    fun thePhotoGoesWithThePlant() = runTest {
        photos.setPhoto("rose", leaves)
        garden.deletePlant("rose")
        assertNull(store.document(OwnerPaths.plant(uid, "rose")))
        assertNull(store.document(OwnerPaths.plantPhoto(uid, "rose")))
        assertNull(photos.observePhoto("rose").first())
    }

    @Test
    fun deletingABedTakesItsPlantsPhotosToo() = runTest {
        photos.setPhoto("money", leaves)
        photos.setPhoto("tulsi", flowers)
        photos.setPhoto("rose", leaves)

        FirestoreBedEditor(store, auth).delete("terrace")

        assertNull(store.document(OwnerPaths.plantPhoto(uid, "money")))
        assertNull(store.document(OwnerPaths.plantPhoto(uid, "tulsi")))
        assertEquals(leaves, photos.observePhoto("rose").first())
    }
}
