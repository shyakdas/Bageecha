package com.bageecha.feature.scan

import com.bageecha.feature.assistant.domain.AiProblem
import com.bageecha.feature.assistant.domain.HealthCheckPrompt
import com.bageecha.feature.garden.data.FirestorePlantEditor
import com.bageecha.feature.garden.data.FirestorePlantPhotoRepository
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.scan.presentation.HealthCheckState
import com.bageecha.feature.scan.presentation.ScanViewModel
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.testing.FakeHealthChecker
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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScanViewModelTest : MainDispatcherTest() {
    private val garden = testGarden(InMemoryDocumentStore().apply { seedSmallGarden() }, TestAuthRepository())
    private val settings = StoredSettingsRepository(MemoryKeyValueStore())
    private val photo = byteArrayOf(1, 2, 3)
    private val store = InMemoryDocumentStore().apply { seedSmallGarden() }
    private val auth = TestAuthRepository()
    private val photoGarden = testGarden(store, auth)
    private val photos = FirestorePlantPhotoRepository(store, auth)

    @Test
    fun aCheckedPhotoBecomesThePickedPlantsPhotoWhenItHasNone() = runTest {
        val vm = ScanViewModel(FakeHealthChecker(), photoGarden, settings, photos, TestPhotoShrinker())
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        vm.onPlantPicked("rose")
        vm.onPhotoTaken(photo)
        advanceUntilIdle()

        assertEquals(PlantPhoto.of(TestPhotoShrinker.small(photo)), photos.observePhoto("rose").first())
    }

    @Test
    fun aPlantThatHasAPhotoKeepsIt() = runTest {
        val own = PlantPhoto.of(byteArrayOf(5))
        photos.setPhoto("tulsi", own)
        val shrinker = TestPhotoShrinker()
        val vm = ScanViewModel(FakeHealthChecker(), photoGarden, settings, photos, shrinker)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        vm.onPlantPicked("tulsi")
        vm.onPhotoTaken(photo)
        advanceUntilIdle()

        assertEquals(own, photos.observePhoto("tulsi").first())
        assertEquals(0, shrinker.calls)
    }

    @Test
    fun noPhotoIsKeptWithoutAPickedPlantOrForAPhotoWithNoPlant() = runTest {
        val notAPlant = FakeHealthChecker { HealthCheckPrompt.parse("""{"isPlant": false}""") }
        val vm = ScanViewModel(notAPlant, photoGarden, settings, photos, TestPhotoShrinker())
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        vm.onPhotoTaken(photo)
        advanceUntilIdle()
        vm.onPlantPicked("money")
        vm.onPhotoTaken(photo)
        advanceUntilIdle()

        assertTrue(photoGarden.observePlants().first().all { photos.observePhoto(it.id).first() == null })
    }

    @Test
    fun readsGeminisAnswerEvenInsideAFence() {
        val check = HealthCheckPrompt.parse(
            """
            ```json
            {"isPlant": true, "plantName": "Rose", "problem": "Black spot", "needsCare": true,
             "confidence": 130, "steps": ["Pick off spotted leaves", " ", "Spray neem oil", "a", "b", "c"]}
            ```
            """.trimIndent(),
        )
        assertTrue(check.isPlant)
        assertEquals("Black spot", check.title)
        assertTrue(check.needsCare)
        assertEquals(100, check.confidencePercent)
        assertEquals(listOf("Pick off spotted leaves", "Spray neem oil", "a", "b"), check.steps)
        assertFalse(HealthCheckPrompt.parse("""{"isPlant": false}""").isPlant)
    }

    @Test
    fun thePromptAsksInTheAppLanguageAndNamesThePickedPlant() {
        val text = HealthCheckPrompt.text("bn", "Desi rose")
        assertTrue("\"bn\"" in text)
        assertTrue("Desi rose" in text)
        assertFalse("owner says" in HealthCheckPrompt.text("en", null))
    }

    @Test
    fun startsWithNoPhotoAndOffersTheOwnersPlants() = runTest {
        val vm = ScanViewModel(FakeHealthChecker(), garden, settings)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertIs<HealthCheckState.Idle>(vm.uiState.value.check)
        assertEquals(listOf("Desi rose", "Money plant", "Tulsi"), vm.uiState.value.plants.map { it.name })
        assertNull(vm.uiState.value.selectedPlantId)
    }

    @Test
    fun aPhotoIsCheckedInTheAppLanguageForThePickedPlant() = runTest {
        settings.setLanguage(AppLanguage.Tamil)
        val checker = FakeHealthChecker()
        val vm = ScanViewModel(checker, garden, settings)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        vm.onPlantPicked("rose")
        vm.onPhotoTaken(photo)
        advanceUntilIdle()

        val done = assertIs<HealthCheckState.Done>(vm.uiState.value.check)
        assertEquals("Black spot", done.check.title)
        assertEquals("ta", checker.language)
        assertEquals("Desi rose", checker.plantName)
        assertEquals("rose", vm.uiState.value.selectedPlantId)
    }

    @Test
    fun pickingThePlantAgainClearsThePick() = runTest {
        val checker = FakeHealthChecker()
        val vm = ScanViewModel(checker, garden, settings)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        vm.onPlantPicked("tulsi")
        vm.onPlantPicked("tulsi")
        advanceUntilIdle()
        assertNull(vm.uiState.value.selectedPlantId)

        vm.onPhotoTaken(photo)
        advanceUntilIdle()
        assertNull(checker.plantName)
    }

    @Test
    fun noPlantInThePhotoSaysSo() = runTest {
        val checker = FakeHealthChecker { HealthCheckPrompt.parse("""{"isPlant": false}""") }
        val vm = ScanViewModel(checker, garden, settings)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        advanceUntilIdle()
        assertIs<HealthCheckState.NotAPlant>(vm.uiState.value.check)
    }

    @Test
    fun aFailedCheckCanBeTriedAgainWithTheSamePhoto() = runTest {
        var online = false
        val checker = FakeHealthChecker { if (online) FakeHealthChecker.BLACK_SPOT else error("offline") }
        val vm = ScanViewModel(checker, garden, settings)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        advanceUntilIdle()
        assertIs<HealthCheckState.Failed>(vm.uiState.value.check)

        online = true
        vm.onRetry()
        advanceUntilIdle()
        val done = assertIs<HealthCheckState.Done>(vm.uiState.value.check)
        assertTrue(done.photo.contentEquals(photo))
        assertEquals(2, checker.calls)
    }

    @Test
    fun aFailedCheckSaysWhyItFailed() = runTest {
        val checker = FakeHealthChecker {
            error("PERMISSION_DENIED: Firebase App Check token is invalid.")
        }
        val vm = ScanViewModel(checker, garden, settings)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        advanceUntilIdle()

        val failed = assertIs<HealthCheckState.Failed>(vm.uiState.value.check)
        assertEquals(AiProblem.APP_CHECK, failed.problem)
        assertTrue("App Check token is invalid" in failed.detail)
    }

    @Test
    fun backingOutOfTheCameraChangesNothing() = runTest {
        val checker = FakeHealthChecker()
        val vm = ScanViewModel(checker, garden, settings)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(null)
        advanceUntilIdle()
        assertIs<HealthCheckState.Idle>(vm.uiState.value.check)
        assertEquals(0, checker.calls)
    }

    @Test
    fun theCheckFillsThePickedPlantsHealth() = runTest {
        val editor = FirestorePlantEditor(store, auth)
        val vm = ScanViewModel(FakeHealthChecker(), photoGarden, settings, photos, TestPhotoShrinker(), editor)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        vm.onPlantPicked("money")
        vm.onPhotoTaken(photo)
        advanceUntilIdle()

        val plant = photoGarden.observePlant("money").first()
        assertEquals(55, plant?.healthPercent)
        assertEquals("Black spot", plant?.issue)
    }
}
