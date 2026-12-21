package com.bageecha.feature.garden

import com.bageecha.feature.garden.presentation.BedFilter
import com.bageecha.feature.garden.presentation.GardenViewModel
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.seedBed
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GardenViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore()
    private val auth = TestAuthRepository()

    private fun viewModel() = GardenViewModel(testGarden(store, auth))

    @Test
    fun totalsComeFromTheStoredGarden() = runTest {
        store.seedSmallGarden()
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val stats = vm.uiState.value.stats
        assertEquals(3, stats.plants)
        assertEquals(2, stats.beds)
        assertEquals(3, stats.needCare)
        val terrace = vm.uiState.value.beds.first { it.name == "Terrace pots" }
        assertEquals(2, terrace.plantCount)
        assertEquals(2, terrace.needCare)
    }

    @Test
    fun anEmptyGardenSaysSo() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isGardenEmpty)
        assertFalse(vm.uiState.value.noMatches)
    }

    @Test
    fun searchKeepsTheWordsWhenNothingMatches() = runTest {
        store.seedSmallGarden()
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onQueryChanged("  front ")
        advanceUntilIdle()
        assertEquals(listOf("Front garden"), vm.uiState.value.beds.map { it.name })

        vm.onQueryChanged("orchid")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.noMatches)
        assertEquals("orchid", vm.uiState.value.query)
    }

    @Test
    fun needsCareHidesBedsWithNothingDue() = runTest {
        store.seedBed("back", "Back fence")
        store.seedSmallGarden()
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onFilterSelected(BedFilter.NeedsCare)
        advanceUntilIdle()

        assertEquals(setOf("Terrace pots", "Front garden"), vm.uiState.value.beds.map { it.name }.toSet())
    }

    @Test
    fun aRefusedReadShowsTheError() = runTest {
        store.failReads = true
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.loadFailed)
        assertFalse(vm.uiState.value.isGardenEmpty)
    }
}
