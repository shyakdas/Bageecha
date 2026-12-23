package com.bageecha.feature.plant

import com.bageecha.feature.garden.data.FirestorePlantEditor
import com.bageecha.feature.garden.data.FirestorePlantPhotoRepository
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.feature.garden.domain.model.NamingState
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.plant.presentation.HealthCheckRun
import com.bageecha.feature.plant.presentation.PlantDetailViewModel
import com.bageecha.testing.FakeHealthChecker
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.TestPhotoShrinker
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlantDetailViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore().apply { seedSmallGarden() }
    private val auth = TestAuthRepository()
    private val garden = testGarden(store, auth)
    private val photos = FirestorePlantPhotoRepository(store, auth)

    @Test
    fun renamingByHandEndsTheWaitForTheAi() = runTest {
        val editor = FirestorePlantEditor(store, auth)
        editor.markWaitingForName("money")
        val vm = PlantDetailViewModel("money", garden, editor = editor)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.canRename)
        assertEquals(NamingState.Pending, vm.uiState.value.plant?.namingState)

        vm.onAskRename()
        advanceUntilIdle()
        assertEquals("Money plant", vm.uiState.value.renameDraft)
        vm.onRenameDraft("  ")
        vm.onSaveRename()
        advanceUntilIdle()
        assertEquals("  ", vm.uiState.value.renameDraft)

        vm.onRenameDraft("Pothos by the door")
        vm.onSaveRename()
        advanceUntilIdle()

        assertNull(vm.uiState.value.renameDraft)
        assertEquals("Pothos by the door", vm.uiState.value.plant?.name)
        assertEquals(NamingState.None, vm.uiState.value.plant?.namingState)
    }

    @Test
    fun aNewPhotoIsSavedSmallAndCanBeRemoved() = runTest {
        val vm = PlantDetailViewModel("money", garden, photos, TestPhotoShrinker())
        keepCollecting(vm.uiState)
        vm.onPhotoTaken(null)
        advanceUntilIdle()
        assertNull(vm.uiState.value.photo)

        vm.onPhotoTaken(byteArrayOf(9, 8))
        advanceUntilIdle()
        assertEquals(PlantPhoto.of(TestPhotoShrinker.small(byteArrayOf(9, 8))), vm.uiState.value.photo)

        vm.onRemovePhoto()
        advanceUntilIdle()
        assertNull(vm.uiState.value.photo)
        assertEquals("Money plant", vm.uiState.value.plant?.name)
    }

    @Test
    fun showsAPhotoSetElsewhereAndDeletingThePlantTakesItToo() = runTest {
        photos.setPhoto("rose", PlantPhoto.of(byteArrayOf(5)))
        val vm = PlantDetailViewModel("rose", garden, photos, TestPhotoShrinker())
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertEquals(PlantPhoto.of(byteArrayOf(5)), vm.uiState.value.photo)

        vm.onAskDelete()
        vm.onConfirmDelete()
        advanceUntilIdle()
        assertNull(photos.observePhoto("rose").first())
        assertTrue(store.paths().none { it.endsWith("/rose") })
    }

    @Test
    fun loadsThePlantWithItsBedAndHistory() = runTest {
        val money = garden.observeTodayTasks().first().first { it.plantId == "money" }
        garden.markDone(money)

        val vm = PlantDetailViewModel("money", garden)
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val plant = assertNotNull(vm.uiState.value.plant)
        assertEquals("Terrace pots", plant.bedName)
        assertEquals(listOf(CareEventType.Water), plant.history.map { it.type })
        assertFalse(vm.uiState.value.isMissing)
    }

    @Test
    fun stepsTickOnAndOff() = runTest {
        val vm = PlantDetailViewModel("rose", garden)
        keepCollecting(vm.uiState)
        vm.onToggleStep(1)
        vm.onToggleStep(2)
        vm.onToggleStep(1)
        advanceUntilIdle()
        assertEquals(setOf(2), vm.uiState.value.doneSteps)
    }

    @Test
    fun anUnknownPlantIsMissing() = runTest {
        val vm = PlantDetailViewModel("nope", garden)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertNull(vm.uiState.value.plant)
        assertTrue(vm.uiState.value.isMissing)
    }

    @Test
    fun aRefusedReadShowsTheError() = runTest {
        store.failReads = true
        val vm = PlantDetailViewModel("money", garden)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.loadFailed)
        assertFalse(vm.uiState.value.isMissing)
    }

    @Test
    fun deletingAPlantAsksFirstThenRemovesItAndItsHistory() = runTest {
        val money = garden.observeTodayTasks().first().first { it.plantId == "money" }
        garden.markDone(money)
        val vm = PlantDetailViewModel("money", garden)
        keepCollecting(vm.uiState)
        val deleted = mutableListOf<Unit>()
        backgroundScope.launch { vm.deleted.collect { deleted += it } }
        advanceUntilIdle()

        vm.onAskDelete()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.askDelete)
        vm.onCancelDelete()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.askDelete)
        assertNotNull(garden.observePlant("money").first())

        vm.onAskDelete()
        vm.onConfirmDelete()
        advanceUntilIdle()
        assertEquals(1, deleted.size)
        assertNull(garden.observePlant("money").first())
        assertFalse(vm.uiState.value.isMissing)
        assertTrue(store.paths().none { it.contains("/plants/money") })
    }

    @Test
    fun healthIsCheckedFromThePlantsOwnPhoto() = runTest {
        photos.setPhoto("money", PlantPhoto.of(byteArrayOf(5)))
        val checker = FakeHealthChecker()
        val editor = FirestorePlantEditor(store, auth)
        val vm = PlantDetailViewModel("money", garden, photos, editor = editor, checker = checker)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.canCheckHealth)
        assertNull(vm.uiState.value.plant?.healthPercent)

        vm.onCheckHealth()
        advanceUntilIdle()

        assertEquals(1, checker.calls)
        assertEquals("Money plant", checker.plantName)
        assertEquals(55, vm.uiState.value.plant?.healthPercent)
        assertEquals("Black spot", vm.uiState.value.plant?.issue)
        assertEquals(HealthCheckRun.Idle, vm.uiState.value.healthCheck)
    }

    @Test
    fun aHealthCheckThatFailsCanBeTriedAgain() = runTest {
        var fail = true
        val checker = FakeHealthChecker { if (fail) error("offline") else FakeHealthChecker.BLACK_SPOT }
        val vm = PlantDetailViewModel(
            "money",
            garden,
            photos,
            TestPhotoShrinker(),
            editor = FirestorePlantEditor(store, auth),
            checker = checker,
        )
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        vm.onCheckHealth(byteArrayOf(7, 7))
        advanceUntilIdle()
        assertEquals(HealthCheckRun.Failed, vm.uiState.value.healthCheck)
        assertNull(vm.uiState.value.plant?.healthPercent)
        // The new photo became the plant's photo, so trying again needs no camera.
        assertNotNull(vm.uiState.value.photo)

        fail = false
        vm.onCheckHealth()
        advanceUntilIdle()
        assertEquals(55, vm.uiState.value.plant?.healthPercent)
    }
}
