package com.bageecha.feature.bed

import com.bageecha.feature.bed.presentation.BedViewModel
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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BedViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore().apply { seedSmallGarden() }
    private val garden = testGarden(store, TestAuthRepository())

    @Test
    fun showsTheBedsPlants() = runTest {
        val vm = BedViewModel("terrace", garden)
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val bed = assertNotNull(vm.uiState.value.bed)
        assertEquals("Terrace pots", bed.bed.name)
        assertEquals(listOf("Money plant", "Tulsi"), bed.plants.map { it.name })
    }

    @Test
    fun anEmptyBedHasNoPlants() = runTest {
        store.seedBed("back", "Back fence")
        val vm = BedViewModel("back", garden)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(assertNotNull(vm.uiState.value.bed).plants.isEmpty())
    }

    @Test
    fun anUnknownBedIsMissing() = runTest {
        val vm = BedViewModel("gone", garden)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isMissing)
    }
}
