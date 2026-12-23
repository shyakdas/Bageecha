package com.bageecha.feature.identify

import com.bageecha.feature.addplant.presentation.AddPlantViewModel
import com.bageecha.feature.addplant.presentation.PhotoCheck
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.feature.identify.domain.PlantGuess
import com.bageecha.feature.identify.domain.PlantIdPrompt
import com.bageecha.feature.identify.domain.PlantIdentifier
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.testGarden
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlantIdentifyTest : MainDispatcherTest() {
    private val garden = testGarden(InMemoryDocumentStore(), TestAuthRepository())
    private val settings = StoredSettingsRepository(MemoryKeyValueStore())
    private val photo = byteArrayOf(1, 2, 3)

    private class FakeIdentifier(private val answer: () -> PlantGuess) : PlantIdentifier {
        var language: String? = null

        override suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess {
            language = languageTag
            return answer()
        }
    }

    @Test
    fun readsGeminisAnswerEvenInsideAFence() {
        val guess = PlantIdPrompt.parse(
            """
            ```json
            {"isPlant": true, "commonName": "Tulsi", "scientificName": "Ocimum tenuiflorum",
             "kind": "tulsi", "sunlight": "FullSun", "waterEveryDays": 2, "feedEveryDays": 30, "confidence": 91}
            ```
            """.trimIndent(),
        )
        assertTrue(guess.isPlant)
        assertEquals("Tulsi", guess.name)
        assertEquals(PlantKind.Tulsi, guess.kind)
        assertEquals(Sunlight.FullSun, guess.sunlight)
        assertEquals(91, guess.confidencePercent)
    }

    @Test
    fun readsHowHealthyThePlantLooks() {
        val guess = PlantIdPrompt.parse(
            """{"isPlant": true, "commonName": "Rose", "confidence": 80, "health": 62, "issue": " Black spot "}""",
        )
        assertEquals(62, guess.healthPercent)
        assertEquals("Black spot", guess.issue)
        val healthy = PlantIdPrompt.parse("""{"isPlant": true, "commonName": "Rose", "health": 0, "issue": ""}""")
        assertNull(healthy.healthPercent)
        assertNull(healthy.issue)
    }

    @Test
    fun unknownOrOutOfRangeValuesAreLeftOut() {
        val guess = PlantIdPrompt.parse(
            """{"isPlant": true, "commonName": "Snake plant", "kind": "cactus", "sunlight": "Moon",
               "waterEveryDays": 90, "confidence": 140}""",
        )
        assertNull(guess.kind)
        assertNull(guess.sunlight)
        assertNull(guess.waterEveryDays)
        assertNull(guess.scientificName)
        assertEquals(100, guess.confidencePercent)
        assertFalse(PlantIdPrompt.parse("""{"isPlant": false}""").isPlant)
    }

    @Test
    fun aNamedPhotoFillsTheFormInTheAppLanguage() = runTest {
        settings.setLanguage(AppLanguage.Hindi)
        val identifier = FakeIdentifier {
            PlantGuess(true, "तुलसी", "Ocimum tenuiflorum", PlantKind.Tulsi, Sunlight.HalfShade, 3, 30, 90)
        }
        val vm = AddPlantViewModel(garden, identifier, settings)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.canIdentify)

        vm.onPhotoTaken(photo)
        advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals("hi", identifier.language)
        assertIs<PhotoCheck.Named>(state.photo)
        assertEquals("तुलसी", state.name)
        assertEquals(PlantKind.Tulsi, state.kind)
        assertEquals(Sunlight.HalfShade, state.sunlight)
        assertEquals(3, state.waterEveryDays)
        assertEquals(28, state.feedEveryDays)
    }

    @Test
    fun aPhotoWithoutAPlantOrAFailedCheckLeavesTheFormAlone() = runTest {
        val notAPlant = AddPlantViewModel(garden, FakeIdentifier { PlantIdPrompt.parse("""{"isPlant": false}""") })
        keepCollecting(notAPlant.uiState)
        notAPlant.onPhotoTaken(photo)
        advanceUntilIdle()
        assertIs<PhotoCheck.NotAPlant>(notAPlant.uiState.value.photo)
        assertEquals("", notAPlant.uiState.value.name)

        val failing = AddPlantViewModel(garden, FakeIdentifier { error("offline") })
        keepCollecting(failing.uiState)
        failing.onPhotoTaken(photo)
        advanceUntilIdle()
        assertIs<PhotoCheck.Failed>(failing.uiState.value.photo)

        failing.onPhotoTaken(null)
        advanceUntilIdle()
        assertIs<PhotoCheck.Failed>(failing.uiState.value.photo)
    }
}
