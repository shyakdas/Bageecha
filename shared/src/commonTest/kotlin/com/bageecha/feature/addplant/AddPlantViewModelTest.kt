package com.bageecha.feature.addplant

import com.bageecha.core.data.OwnerPaths
import com.bageecha.feature.addplant.presentation.AddPlantViewModel
import com.bageecha.feature.addplant.presentation.PhotoCheck
import com.bageecha.feature.garden.data.FirestorePlantPhotoRepository
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.identify.domain.PlantGuess
import com.bageecha.feature.identify.domain.PlantIdentifier
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.TestPhotoShrinker
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AddPlantViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore()
    private val auth = TestAuthRepository()
    private val garden = testGarden(store, auth)
    private val photos = FirestorePlantPhotoRepository(store, auth)
    private val settings = StoredSettingsRepository(MemoryKeyValueStore())
    private val photo = byteArrayOf(1, 2, 3)

    private class FixedIdentifier(private val guess: PlantGuess) : PlantIdentifier {
        override suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess = guess
    }

    private fun guess(isPlant: Boolean) = PlantGuess(
        isPlant = isPlant,
        name = "Mogra",
        scientificName = "Jasminum sambac",
        kind = PlantKind.Jasmine,
        sunlight = null,
        waterEveryDays = null,
        feedEveryDays = null,
        confidencePercent = 90,
    )

    @Test
    fun thePhotoTakenForTheCheckIsKeptWithTheNewPlant() = runTest {
        val shrinker = TestPhotoShrinker()
        val vm = AddPlantViewModel(garden, FixedIdentifier(guess(isPlant = true)), settings, shrinker, photos)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        advanceUntilIdle()
        assertIs<PhotoCheck.Named>(vm.uiState.value.photo)

        vm.onSave(defaultName = "Plant", defaultBed = "My garden")
        advanceUntilIdle()

        assertEquals("Mogra", vm.uiState.value.savedName)
        val saved = garden.observePlants().first().single()
        assertEquals(PlantPhoto.of(TestPhotoShrinker.small(photo)), photos.observePhoto(saved.id).first())
        assertNull(store.document(OwnerPaths.plant(TestAuthRepository.Asha.uid, saved.id))?.get("photo"))
        assertEquals(1, shrinker.calls)
    }

    @Test
    fun aPhotoWithNoPlantInItIsNotKept() = runTest {
        val shrinker = TestPhotoShrinker()
        val vm = AddPlantViewModel(garden, FixedIdentifier(guess(isPlant = false)), settings, shrinker, photos)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        advanceUntilIdle()
        vm.onSave(defaultName = "Plant", defaultBed = "My garden")
        advanceUntilIdle()

        assertNull(photos.observePhoto(garden.observePlants().first().single().id).first())
        assertEquals(0, shrinker.calls)
    }

    @Test
    fun withoutAPhotoThePlantHasNone() = runTest {
        val vm = AddPlantViewModel(garden, null, settings, TestPhotoShrinker(), photos)
        keepCollecting(vm.uiState)
        vm.onSave(defaultName = "Plant", defaultBed = "My garden")
        advanceUntilIdle()
        assertNull(photos.observePhoto(garden.observePlants().first().single().id).first())
        assertTrue(store.paths().none { it.contains("/plantPhotos/") })
    }

    @Test
    fun wateringAndFeedingStayInRange() = runTest {
        val vm = AddPlantViewModel(garden)
        keepCollecting(vm.uiState)
        repeat(5) { vm.onFewerDays() }
        advanceUntilIdle()
        assertEquals(AddPlantViewModel.MIN_DAYS, vm.uiState.value.waterEveryDays)
        repeat(20) { vm.onMoreDays() }
        advanceUntilIdle()
        assertEquals(AddPlantViewModel.MAX_DAYS, vm.uiState.value.waterEveryDays)
        repeat(5) { vm.onFewerFeedDays() }
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.feedEveryDays)
    }

    @Test
    fun suggestsTheFirstBed() = runTest {
        store.seedSmallGarden()
        val vm = AddPlantViewModel(garden)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.bedNames.size)
        assertTrue(vm.uiState.value.bedName in vm.uiState.value.bedNames)
    }

    @Test
    fun savingAddsThePlantToAnExistingBed() = runTest {
        store.seedSmallGarden()
        val vm = AddPlantViewModel(garden)
        keepCollecting(vm.uiState)
        vm.onKindPicked(PlantKind.Jasmine)
        vm.onNameChanged("  Mogra  ")
        vm.onBedChanged("terrace POTS")
        vm.onSave(defaultName = "Plant", defaultBed = "My garden")
        advanceUntilIdle()

        assertEquals("Mogra", vm.uiState.value.savedName)
        val terrace = garden.observeBeds().first().single { it.name == "Terrace pots" }
        assertEquals(3, terrace.plantCount)
    }

    @Test
    fun blankFieldsUseTheDefaultsAndMakeTheBed() = runTest {
        val vm = AddPlantViewModel(garden)
        keepCollecting(vm.uiState)
        vm.onSave(defaultName = "Plant", defaultBed = "My garden")
        advanceUntilIdle()

        assertEquals("Plant", vm.uiState.value.savedName)
        assertEquals(listOf("My garden"), garden.observeBeds().first().map { it.name })
    }

    @Test
    fun savingSignedOutFails() = runTest {
        auth.owner.value = null
        val vm = AddPlantViewModel(garden)
        keepCollecting(vm.uiState)
        vm.onSave(defaultName = "Plant", defaultBed = "My garden")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.saveFailed)
        assertNull(vm.uiState.value.savedName)
        assertNull(store.document(OwnerPaths.beds(TestAuthRepository.Asha.uid)))
    }
}
