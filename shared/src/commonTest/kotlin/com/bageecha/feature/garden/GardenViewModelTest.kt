package com.bageecha.feature.garden

import com.bageecha.feature.garden.data.FakeGardenRepository
import com.bageecha.feature.garden.presentation.BedFilter
import com.bageecha.feature.garden.presentation.GardenViewModel
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.keepCollecting
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GardenViewModelTest : MainDispatcherTest() {
    @Test
    fun totalsMatchThePrototype() = runTest {
        val vm = GardenViewModel(FakeGardenRepository())
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val stats = vm.uiState.value.stats
        assertEquals(500, stats.plants)
        assertEquals(6, stats.beds)
        assertEquals(11, stats.needCare)
    }

    @Test
    fun searchMatchesBedOrPlantKind() = runTest {
        val vm = GardenViewModel(FakeGardenRepository())
        keepCollecting(vm.uiState)
        vm.onQueryChanged("  rose ")
        advanceUntilIdle()
        assertEquals(listOf("Rose bed"), vm.uiState.value.beds.map { it.name })

        vm.onQueryChanged("hibiscus")
        advanceUntilIdle()
        assertEquals(listOf("Front garden"), vm.uiState.value.beds.map { it.name })

        vm.onQueryChanged("cactus")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isEmpty)
    }

    @Test
    fun needsCareHidesHealthyBeds() = runTest {
        val vm = GardenViewModel(FakeGardenRepository())
        keepCollecting(vm.uiState)
        vm.onFilterSelected(BedFilter.NeedsCare)
        advanceUntilIdle()

        val beds = vm.uiState.value.beds
        assertEquals(5, beds.size)
        assertTrue(beds.none { it.name == "Rose bed" })
    }
}
