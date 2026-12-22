package com.bageecha.feature.scan

import com.bageecha.feature.assistant.domain.HealthCheckPrompt
import com.bageecha.feature.scan.presentation.HealthCheckState
import com.bageecha.feature.scan.presentation.ScanViewModel
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.testing.FakeHealthChecker
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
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
        assertIs<HealthCheckState.Looking>(vm.uiState.value.check)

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
    fun backingOutOfTheCameraChangesNothing() = runTest {
        val checker = FakeHealthChecker()
        val vm = ScanViewModel(checker, garden, settings)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(null)
        advanceUntilIdle()
        assertIs<HealthCheckState.Idle>(vm.uiState.value.check)
        assertEquals(0, checker.calls)
    }
}
