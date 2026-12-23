package com.bageecha.feature.addplant

import com.bageecha.core.data.OwnerPaths
import com.bageecha.feature.addplant.presentation.AddPlantViewModel
import com.bageecha.feature.addplant.presentation.PhotoCheck
import com.bageecha.feature.garden.data.FirestorePlantEditor
import com.bageecha.feature.garden.data.FirestorePlantPhotoRepository
import com.bageecha.feature.garden.domain.model.NamingState
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.identify.data.PlantNamingQueue
import com.bageecha.feature.identify.domain.PlantGuess
import com.bageecha.feature.identify.domain.PlantIdentifier
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.TestNetwork
import com.bageecha.testing.TestPhotoShrinker
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class AddPlantViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore()
    private val auth = TestAuthRepository()
    private val garden = testGarden(store, auth)
    private val photos = FirestorePlantPhotoRepository(store, auth)
    private val settings = StoredSettingsRepository(MemoryKeyValueStore())
    private val editor = FirestorePlantEditor(store, auth)
    private val photo = byteArrayOf(1, 2, 3)

    private class FixedIdentifier(private val guess: PlantGuess) : PlantIdentifier {
        val asked = mutableListOf<ByteArray>()

        override suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess {
            asked += photoJpeg
            return guess
        }
    }

    /** Still looking until [answer] completes; notes when it was stopped. */
    private class SlowIdentifier : PlantIdentifier {
        val answer = CompletableDeferred<PlantGuess>()
        var stopped = false

        override suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess {
            try {
                return answer.await()
            } catch (e: CancellationException) {
                stopped = true
                throw e
            }
        }
    }

    /** Runs the background naming queue too: advanceUntilIdle stops once only background work is left. */
    private fun TestScope.settle() {
        advanceTimeBy(10.minutes)
        runCurrent()
    }

    private fun queue(identifier: PlantIdentifier) =
        PlantNamingQueue(editor, photos, identifier, settings, TestNetwork())

    private fun guess(isPlant: Boolean, name: String = "Mogra") = PlantGuess(
        isPlant = isPlant,
        name = name,
        scientificName = "Jasminum sambac",
        kind = PlantKind.Jasmine,
        sunlight = null,
        waterEveryDays = null,
        feedEveryDays = null,
        confidencePercent = 90,
    )

    @Test
    fun theHealthSeenInTheAddPlantPhotoIsSavedWithThePlant() = runTest {
        val sick = guess(isPlant = true).copy(healthPercent = 58, issue = "Leaf spots")
        val vm = AddPlantViewModel(garden, FixedIdentifier(sick), settings, TestPhotoShrinker(), photos)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        advanceUntilIdle()

        vm.onSave(defaultName = "Plant", defaultBed = "My garden")
        advanceUntilIdle()

        val saved = garden.observePlants().first().single()
        assertEquals(58, saved.healthPercent)
        assertEquals("Leaf spots", saved.issue)
    }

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

    @Test
    fun savingBeforeTheAiAnswersSavesAtOnceAndNamesThePlantInTheBackground() = runTest {
        store.seedSmallGarden()
        val looking = SlowIdentifier()
        val naming = queue(FixedIdentifier(guess(isPlant = true)))
        val vm = AddPlantViewModel(garden, looking, settings, TestPhotoShrinker(), photos, naming = naming)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        advanceUntilIdle()
        assertIs<PhotoCheck.Looking>(vm.uiState.value.photo)
        assertTrue(vm.uiState.value.canNameLater)

        vm.onSave(defaultName = "Plant", defaultBed = "My garden", placeholder = "New plant %1\$d")
        advanceUntilIdle()

        assertTrue(looking.stopped)
        assertEquals("New plant 4", vm.uiState.value.savedName)
        val saved = garden.observePlants().first().single { it.name == "New plant 4" }
        assertEquals(NamingState.Pending, saved.namingState)
        assertEquals(PlantPhoto.of(TestPhotoShrinker.small(photo)), photos.observePhoto(saved.id).first())
        assertEquals(listOf(saved.id), editor.observeWaitingForName().first().map { it.id })
    }

    @Test
    fun theQueueNamesThePlantFromTheFullPhotoHandedOver() = runTest {
        val namer = FixedIdentifier(guess(isPlant = true))
        val naming = queue(namer)
        val vm = AddPlantViewModel(garden, SlowIdentifier(), settings, TestPhotoShrinker(), photos, naming = naming)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        vm.onSave(defaultName = "Plant", defaultBed = "My garden", placeholder = "New plant %1\$d")
        advanceUntilIdle()

        naming.start(backgroundScope)
        settle()

        // The photo as taken, not the small copy kept with the plant.
        assertContentEquals(photo, namer.asked.single())
        val named = garden.observePlants().first().single()
        assertEquals("Mogra", named.name)
        assertEquals(PlantKind.Jasmine, named.kind)
        assertEquals(NamingState.None, named.namingState)
    }

    @Test
    fun savingAfterTheAiAnsweredNeedsNoBackgroundNaming() = runTest {
        val vm = AddPlantViewModel(
            garden,
            FixedIdentifier(guess(isPlant = true)),
            settings,
            TestPhotoShrinker(),
            photos,
            naming = queue(FixedIdentifier(guess(isPlant = true, name = "Rose"))),
        )
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        advanceUntilIdle()
        assertIs<PhotoCheck.Named>(vm.uiState.value.photo)

        vm.onSave(defaultName = "Plant", defaultBed = "My garden", placeholder = "New plant %1\$d")
        advanceUntilIdle()

        val saved = garden.observePlants().first().single()
        assertEquals("Mogra", saved.name)
        assertEquals(NamingState.None, saved.namingState)
        assertTrue(editor.observeWaitingForName().first().isEmpty())
    }

    @Test
    fun aNameTypedBeforeTheAiAnswersIsKeptAndOnlyTheCareIsFilledIn() = runTest {
        val looking = SlowIdentifier()
        val naming = queue(FixedIdentifier(guess(isPlant = true)))
        val vm = AddPlantViewModel(garden, looking, settings, TestPhotoShrinker(), photos, naming = naming)
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        vm.onNameChanged("Our mogra")
        vm.onSave(defaultName = "Plant", defaultBed = "My garden", placeholder = "New plant %1\$d")
        advanceUntilIdle()

        assertEquals("Our mogra", vm.uiState.value.savedName)
        val waiting = editor.observeWaitingForName().first().single()
        assertTrue(waiting.keepName)
        assertEquals(NamingState.None, garden.observePlants().first().single().namingState)

        naming.start(backgroundScope)
        settle()

        val named = garden.observePlants().first().single()
        assertEquals("Our mogra", named.name)
        assertEquals(PlantKind.Jasmine, named.kind)
        assertTrue(editor.observeWaitingForName().first().isEmpty())
    }

    @Test
    fun withoutAPlantInThePhotoNothingWaitsForAName() = runTest {
        val vm = AddPlantViewModel(
            garden,
            FixedIdentifier(guess(isPlant = false)),
            settings,
            TestPhotoShrinker(),
            photos,
            naming = queue(FixedIdentifier(guess(isPlant = true))),
        )
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(photo)
        advanceUntilIdle()
        vm.onSave(defaultName = "Plant", defaultBed = "My garden", placeholder = "New plant %1\$d")
        advanceUntilIdle()

        assertEquals("Plant", vm.uiState.value.savedName)
        assertFalse(editor.observeWaitingForName().first().any())
    }
}
