package com.bageecha.feature.identify

import com.bageecha.core.data.OwnerPaths
import com.bageecha.feature.garden.data.FirestorePlantEditor
import com.bageecha.feature.garden.data.FirestorePlantPhotoRepository
import com.bageecha.feature.garden.domain.NewPlant
import com.bageecha.feature.garden.domain.model.NamingState
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.feature.identify.data.PlantNamingQueue
import com.bageecha.feature.identify.domain.PlantGuess
import com.bageecha.feature.identify.domain.PlantIdentifier
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.TestNetwork
import com.bageecha.testing.testGarden
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class PlantNamingQueueTest {
    private val store = InMemoryDocumentStore()
    private val auth = TestAuthRepository()
    private val garden = testGarden(store, auth)
    private val editor = FirestorePlantEditor(store, auth)
    private val photos = FirestorePlantPhotoRepository(store, auth)
    private val settings = StoredSettingsRepository(MemoryKeyValueStore())
    private val network = TestNetwork()

    /** Answers from [answer], keeping every photo it was asked about and the language. */
    private class ScriptedIdentifier(private val answer: suspend (ByteArray) -> PlantGuess) : PlantIdentifier {
        val asked = mutableListOf<ByteArray>()
        var language: String? = null

        override suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess {
            asked += photoJpeg
            language = languageTag
            return answer(photoJpeg)
        }
    }

    private fun guess(name: String, isPlant: Boolean = true) = PlantGuess(
        isPlant = isPlant,
        name = name,
        scientificName = null,
        kind = PlantKind.Jasmine,
        sunlight = Sunlight.HalfShade,
        waterEveryDays = 3,
        feedEveryDays = 30,
        confidencePercent = 90,
    )

    /** A plant saved with its photo, as Add plant saves it. */
    private suspend fun addWithPhoto(name: String, photo: ByteArray): String {
        val plant = garden.addPlant(NewPlant(name, PlantKind.Money, "Terrace pots", Sunlight.FullSun, 2, 14))
        photos.setPhoto(plant.id, PlantPhoto.of(photo))
        return plant.id
    }

    /** A plant saved before the AI named it: placeholder name, photo, waiting mark (kept after a restart). */
    private suspend fun addWaiting(name: String, photo: ByteArray, keepName: Boolean = false): String =
        addWithPhoto(name, photo).also { editor.markWaitingForName(it, keepName) }

    private suspend fun plant(id: String): Plant = checkNotNull(garden.observePlant(id).first())

    /** Runs the background naming queue too: advanceUntilIdle stops once only background work is left. */
    private fun TestScope.settle() {
        advanceTimeBy(10.minutes)
        runCurrent()
    }

    private fun TestScope.start(identifier: PlantIdentifier): PlantNamingQueue =
        PlantNamingQueue(editor, photos, identifier, settings, network).also { it.start(backgroundScope) }

    @Test
    fun namesWaitingPlantsInTheOrderTheyWereAddedAndFillsTheirCare() = runTest {
        settings.setLanguage(AppLanguage.Hindi)
        val names = mapOf(1 to "Mogra", 2 to "Tulsi", 10 to "Gulab")
        val first = addWaiting("New plant 1", byteArrayOf(1))
        val second = addWaiting("New plant 2", byteArrayOf(2))
        val tenth = addWaiting("New plant 10", byteArrayOf(10))
        val identifier = ScriptedIdentifier { photo -> guess(names.getValue(photo.first().toInt())) }

        start(identifier)
        settle()

        assertEquals(listOf<Byte>(1, 2, 10), identifier.asked.map { it.first() })
        assertEquals("hi", identifier.language)
        assertEquals(listOf("Mogra", "Tulsi", "Gulab"), listOf(first, second, tenth).map { plant(it).name })
        val named = plant(first)
        assertEquals(NamingState.None, named.namingState)
        assertEquals(PlantKind.Jasmine, named.kind)
        assertEquals(Sunlight.HalfShade, named.sunlight)
        assertEquals(3, named.waterEveryDays)
        assertEquals(28, named.feedEveryDays)
    }

    @Test
    fun noPlantInThePhotoOrRepeatedFailuresLeaveItForTheOwner() = runTest {
        val notAPlant = addWaiting("New plant 1", byteArrayOf(1))
        val broken = addWaiting("New plant 2", byteArrayOf(2))
        val identifier = ScriptedIdentifier { photo ->
            if (photo.first() == 1.toByte()) guess("", isPlant = false) else error("Gemini said no")
        }

        start(identifier)
        settle()

        assertEquals(NamingState.Failed, plant(notAPlant).namingState)
        assertEquals(NamingState.Failed, plant(broken).namingState)
        assertEquals("New plant 1", plant(notAPlant).name)
        assertEquals(PlantNamingQueue.MAX_TRIES, identifier.asked.count { it.first() == 2.toByte() })
    }

    @Test
    fun aBusyGeminiIsTriedAgainLater() = runTest {
        val id = addWaiting("New plant 1", byteArrayOf(1))
        var calls = 0
        val identifier = ScriptedIdentifier {
            calls++
            if (calls == 1) error("503 overloaded, try again later") else guess("Mogra")
        }

        start(identifier)
        settle()

        assertEquals(2, identifier.asked.size)
        assertEquals("Mogra", plant(id).name)
    }

    @Test
    fun aNameChangedWhileTheAiLookedIsKeptAndTheCareIsFilledIn() = runTest {
        val id = addWaiting("New plant 1", byteArrayOf(1))
        val answer = CompletableDeferred<Unit>()
        val identifier = ScriptedIdentifier {
            answer.await()
            guess("Mogra")
        }
        start(identifier)
        settle()
        // Changed on another phone, say, without ending the wait.
        store.merge(
            OwnerPaths.plant(TestAuthRepository.Asha.uid, id),
            buildJsonObject { put("name", JsonPrimitive("Our tulsi")) },
        )

        answer.complete(Unit)
        settle()

        val kept = plant(id)
        assertEquals("Our tulsi", kept.name)
        assertEquals(PlantKind.Jasmine, kept.kind)
        assertEquals(3, kept.waterEveryDays)
        assertEquals(NamingState.None, kept.namingState)
    }

    @Test
    fun aNameTheOwnerTypedOnAddPlantIsKeptAndOnlyTheCareIsFilledIn() = runTest {
        val id = addWaiting("Our mogra", byteArrayOf(1), keepName = true)
        // The owner named it, so the list shows their name, not "Naming…".
        assertEquals(NamingState.None, plant(id).namingState)
        val identifier = ScriptedIdentifier { guess("Jasmine") }

        start(identifier)
        settle()

        val named = plant(id)
        assertEquals(1, identifier.asked.size)
        assertEquals("Our mogra", named.name)
        assertEquals(PlantKind.Jasmine, named.kind)
        assertEquals(Sunlight.HalfShade, named.sunlight)
        assertEquals(28, named.feedEveryDays)
        assertTrue(editor.observeWaitingForName().first().isEmpty())
    }

    @Test
    fun whatTheAiLeavesOutKeepsTheCareThePlantWasSavedWith() = runTest {
        val plant = garden.addPlant(NewPlant("New plant 1", PlantKind.Tulsi, "Terrace pots", Sunlight.Shade, 5, 21))
        photos.setPhoto(plant.id, PlantPhoto.of(byteArrayOf(1)))
        editor.markWaitingForName(plant.id)
        val identifier = ScriptedIdentifier {
            guess("Tulsi").copy(kind = null, sunlight = null, waterEveryDays = null, feedEveryDays = null)
        }

        start(identifier)
        settle()

        val named = plant(plant.id)
        assertEquals("Tulsi", named.name)
        assertEquals(PlantKind.Tulsi, named.kind)
        assertEquals(Sunlight.Shade, named.sunlight)
        assertEquals(5, named.waterEveryDays)
        assertEquals(21, named.feedEveryDays)
    }

    @Test
    fun aPlantTheOwnerNamedJustStopsWaitingWhenTheAiCantHelp() = runTest {
        val id = addWaiting("Our mogra", byteArrayOf(1), keepName = true)

        start(ScriptedIdentifier { guess("", isPlant = false) })
        settle()

        val kept = plant(id)
        assertEquals("Our mogra", kept.name)
        assertEquals(PlantKind.Money, kept.kind)
        assertEquals(NamingState.None, kept.namingState)
        assertTrue(editor.observeWaitingForName().first().isEmpty())
    }

    @Test
    fun waitsWhileOfflineAndSkipsAPlantRenamedByHand() = runTest {
        network.isOnline.value = false
        val renamed = addWaiting("New plant 1", byteArrayOf(1))
        val waiting = addWaiting("New plant 2", byteArrayOf(2))
        val identifier = ScriptedIdentifier { guess("Mogra") }
        start(identifier)
        settle()
        assertTrue(identifier.asked.isEmpty())
        assertEquals(NamingState.Pending, plant(waiting).namingState)

        editor.rename(renamed, "Our tulsi")
        network.isOnline.value = true
        settle()

        assertEquals(listOf<Byte>(2), identifier.asked.map { it.first() })
        assertEquals("Our tulsi", plant(renamed).name)
        assertEquals(NamingState.None, plant(renamed).namingState)
        assertEquals("Mogra", plant(waiting).name)
    }

    @Test
    fun asksWithThePhotoHandedOverWhenItHasItAndGivesUpWithoutAnyPhoto() = runTest {
        val id = addWithPhoto("New plant 1", byteArrayOf(1))
        val noPhoto = garden.addPlant(NewPlant("New plant 2", PlantKind.Money, "Terrace pots", Sunlight.FullSun, 2))
        editor.markWaitingForName(noPhoto.id)
        val identifier = ScriptedIdentifier { guess("Mogra") }
        val queue = PlantNamingQueue(editor, photos, identifier, settings, network)
        queue.nameLater(id, byteArrayOf(1, 2, 3, 4))
        assertEquals(NamingState.Pending, plant(id).namingState)

        queue.start(backgroundScope)
        settle()

        assertEquals(listOf(listOf<Byte>(1, 2, 3, 4)), identifier.asked.map { it.toList() })
        assertEquals("Mogra", plant(id).name)
        assertEquals(NamingState.Failed, plant(noPhoto.id).namingState)
    }

    @Test
    fun theHealthSeenInTheSamePhotoFillsTheHealthTile() = runTest {
        val id = addWaiting("New plant 1", byteArrayOf(1))
        val identifier = ScriptedIdentifier { guess("Mogra").copy(healthPercent = 64, issue = "Yellow leaves") }

        start(identifier)
        settle()

        val named = plant(id)
        assertEquals("Mogra", named.name)
        assertEquals(64, named.healthPercent)
        assertEquals("Yellow leaves", named.issue)
    }
}
