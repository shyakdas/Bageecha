package com.bageecha.feature.addplant

import com.bageecha.feature.addplant.presentation.AddPlantViewModel
import com.bageecha.feature.addplant.presentation.PhotoStep
import com.bageecha.feature.garden.data.FakeGardenRepository
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.testing.MainDispatcherTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AddPlantViewModelTest : MainDispatcherTest() {
    @Test
    fun photoGivesANameGuess() = runTest {
        val vm = AddPlantViewModel(FakeGardenRepository())
        vm.onTakePhoto()
        assertEquals(PhotoStep.Looking, vm.uiState.value.photo)
        advanceUntilIdle()

        assertEquals(PhotoStep.Taken, vm.uiState.value.photo)
        assertEquals(PlantKind.Jasmine, vm.uiState.value.guess?.kind)
        vm.onUseGuess()
        assertEquals("Jasmine", vm.uiState.value.name)
        assertTrue(vm.uiState.value.guessUsed)
    }

    @Test
    fun wateringStaysBetweenOneAndFourteenDays() {
        val vm = AddPlantViewModel(FakeGardenRepository())
        repeat(5) { vm.onFewerDays() }
        assertEquals(AddPlantViewModel.MIN_DAYS, vm.uiState.value.waterEveryDays)
        repeat(20) { vm.onMoreDays() }
        assertEquals(AddPlantViewModel.MAX_DAYS, vm.uiState.value.waterEveryDays)
    }

    @Test
    fun savingAddsThePlantToItsBed() = runTest {
        val garden = FakeGardenRepository()
        val vm = AddPlantViewModel(garden)
        vm.onNameChanged("  Mogra  ")
        vm.onBedPicked("Terrace pots")
        vm.onSave(defaultName = "Plant")
        advanceUntilIdle()

        assertEquals("Mogra", vm.uiState.value.savedName)
        val terrace = garden.observeBeds().first().first { it.name == "Terrace pots" }
        assertEquals(86, terrace.plantCount)
    }

    @Test
    fun anEmptyNameUsesTheDefault() = runTest {
        val vm = AddPlantViewModel(FakeGardenRepository())
        vm.onSave(defaultName = "Plant")
        advanceUntilIdle()
        assertEquals("Plant", vm.uiState.value.savedName)
    }
}
