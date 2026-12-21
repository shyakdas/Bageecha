package com.bageecha.feature.plant

import com.bageecha.feature.garden.data.FakeGardenRepository
import com.bageecha.feature.plant.presentation.PlantDetailViewModel
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.keepCollecting
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PlantDetailViewModelTest : MainDispatcherTest() {
    @Test
    fun loadsThePlantAndItsCarePlan() = runTest {
        val vm = PlantDetailViewModel("hibiscus", FakeGardenRepository())
        keepCollecting(vm.uiState)
        runCurrent()

        val plant = vm.uiState.value.plant
        assertNotNull(plant)
        assertEquals(3, plant.diagnosis?.steps?.size)
    }

    @Test
    fun stepsTickOnAndOff() = runTest {
        val vm = PlantDetailViewModel("hibiscus", FakeGardenRepository())
        keepCollecting(vm.uiState)
        vm.onToggleStep(1)
        vm.onToggleStep(2)
        vm.onToggleStep(1)
        runCurrent()
        assertEquals(setOf(2), vm.uiState.value.doneSteps)
    }

    @Test
    fun voiceNoteKeepsItsLength() = runTest {
        val vm = PlantDetailViewModel("hibiscus", FakeGardenRepository())
        keepCollecting(vm.uiState)
        vm.onToggleRecording()
        advanceTimeBy(3_500)
        vm.onToggleRecording()
        runCurrent()

        val state = vm.uiState.value
        assertFalse(state.isRecording)
        assertEquals(3, state.voiceNotes.single().seconds)
    }

    @Test
    fun unknownPlantShowsNothing() = runTest {
        val vm = PlantDetailViewModel("nope", FakeGardenRepository())
        keepCollecting(vm.uiState)
        runCurrent()
        assertNull(vm.uiState.value.plant)
        assertFalse(vm.uiState.value.isLoading)
    }
}
