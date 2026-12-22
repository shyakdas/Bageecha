package com.bageecha.feature.bed

import com.bageecha.feature.bed.presentation.BedDialog
import com.bageecha.feature.bed.presentation.BedViewModel
import com.bageecha.feature.garden.data.FirestoreBedEditor
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.seedBed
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

class BedViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore().apply { seedSmallGarden() }
    private val auth = TestAuthRepository()
    private val garden = testGarden(store, auth)
    private val editor = FirestoreBedEditor(store, auth)

    private fun viewModel(bedId: String) = BedViewModel(bedId, garden, editor)

    @Test
    fun showsTheBedsPlants() = runTest {
        val vm = viewModel("terrace")
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val bed = assertNotNull(vm.uiState.value.bed)
        assertEquals("Terrace pots", bed.bed.name)
        assertEquals(listOf("Money plant", "Tulsi"), bed.plants.map { it.name })
    }

    @Test
    fun anEmptyBedHasNoPlants() = runTest {
        store.seedBed("back", "Back fence")
        val vm = viewModel("back")
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(assertNotNull(vm.uiState.value.bed).plants.isEmpty())
    }

    @Test
    fun anUnknownBedIsMissing() = runTest {
        val vm = viewModel("gone")
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isMissing)
    }

    @Test
    fun renamesTheBed() = runTest {
        val vm = viewModel("terrace")
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        vm.onAskRename()
        advanceUntilIdle()
        assertEquals(BedDialog.Rename, vm.uiState.value.dialog)
        assertEquals("Terrace pots", vm.uiState.value.nameDraft)
        assertFalse(vm.uiState.value.canSaveName)

        vm.onNameChange("  Balcony pots ")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.canSaveName)
        vm.onSaveName()
        advanceUntilIdle()

        assertNull(vm.uiState.value.dialog)
        assertEquals("Balcony pots", assertNotNull(vm.uiState.value.bed).bed.name)
        assertEquals("Balcony pots", garden.observePlant("money").first()?.bedName)
    }

    @Test
    fun deletingTheBedRemovesItsPlantsAndHistory() = runTest {
        val money = garden.observeTodayTasks().first().first { it.plantId == "money" }
        garden.markDone(money)
        val vm = viewModel("terrace")
        keepCollecting(vm.uiState)
        val deleted = mutableListOf<Unit>()
        backgroundScope.launch { vm.deleted.collect { deleted += it } }
        advanceUntilIdle()

        vm.onAskDelete()
        vm.onConfirmDelete()
        advanceUntilIdle()

        assertEquals(1, deleted.size)
        assertTrue(store.paths().none { it.contains("/beds/terrace") })
        assertTrue(store.paths().none { it.contains("/plants/money") || it.contains("/plants/tulsi") })
        assertTrue(store.paths().any { it.contains("/plants/rose") })
        assertFalse(vm.uiState.value.isMissing)
    }

    @Test
    fun deletingTheLastPlantRemovesItsEmptyBed() = runTest {
        garden.deletePlant("rose")
        advanceUntilIdle()
        assertTrue(store.paths().none { it.contains("/beds/front") })

        garden.deletePlant("money")
        advanceUntilIdle()
        assertTrue(store.paths().any { it.contains("/beds/terrace") })
    }
}
