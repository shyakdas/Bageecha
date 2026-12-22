package com.bageecha.feature.tips

import com.bageecha.feature.garden.domain.NewPlant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.feature.reminders.data.FirestoreReminderRepository
import com.bageecha.feature.reminders.domain.ReminderType
import com.bageecha.feature.tips.data.StoredTipsRepository
import com.bageecha.feature.tips.domain.TipId
import com.bageecha.feature.tips.domain.TipStep
import com.bageecha.feature.tips.presentation.TipsViewModel
import com.bageecha.testing.FixedClock
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TipsViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore()
    private val phone = MemoryKeyValueStore()
    private val tips = StoredTipsRepository(phone)

    private fun viewModel(auth: TestAuthRepository = TestAuthRepository()) = TipsViewModel(
        tips,
        auth,
        testGarden(store, auth),
        FirestoreReminderRepository(store, auth, FixedClock),
    )

    @Test
    fun aNewGardenWalksThroughEveryStep() = runTest {
        val auth = TestAuthRepository()
        val garden = testGarden(store, auth)
        val reminders = FirestoreReminderRepository(store, auth, FixedClock)
        val vm = viewModel(auth)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertEquals(TipStep.AddPlant, vm.uiState.value.step)
        assertFalse(vm.uiState.value.stepAlreadyDone)
        assertEquals(1, vm.uiState.value.stepNumber)

        garden.addPlant(NewPlant("Tulsi", PlantKind.Tulsi, "Balcony", Sunlight.FullSun, waterEveryDays = 1))
        advanceUntilIdle()
        assertEquals(TipStep.Reminder, vm.uiState.value.step)

        reminders.add(ReminderType.Water, null, LocalTime(7, 0))
        advanceUntilIdle()
        assertEquals(TipStep.TodayList, vm.uiState.value.step)

        vm.onNext()
        advanceUntilIdle()
        assertEquals(TipStep.HealthCheck, vm.uiState.value.step)
        assertTrue(vm.uiState.value.isLastStep)

        vm.onTargetUsed(TipId.HealthCheck)
        advanceUntilIdle()
        assertNull(vm.uiState.value.step)
    }

    @Test
    fun aGardenThatAlreadyHasPlantsGetsNoTips() = runTest {
        store.seedSmallGarden()
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertNull(vm.uiState.value.step)
        assertFalse(tips.progress.value.started)
    }

    @Test
    fun nothingStartsWhileSignedOut() = runTest {
        val vm = viewModel(TestAuthRepository(signedIn = null))
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertNull(vm.uiState.value.step)
        assertFalse(tips.progress.value.started)
    }

    @Test
    fun skipTipsIsRememberedOnThePhone() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertEquals(TipStep.AddPlant, vm.uiState.value.step)

        vm.onSkip()
        advanceUntilIdle()
        assertNull(vm.uiState.value.step)
        assertTrue(StoredTipsRepository(phone).progress.value.finished)

        val auth = TestAuthRepository()
        val reopened = TipsViewModel(
            StoredTipsRepository(phone),
            auth,
            testGarden(store, auth),
            FirestoreReminderRepository(store, auth, FixedClock),
        )
        keepCollecting(reopened.uiState)
        advanceUntilIdle()
        assertNull(reopened.uiState.value.step)
    }

    @Test
    fun showTipsAgainStartsOverAndOffersNextForStepsAlreadyDone() = runTest {
        store.seedSmallGarden()
        tips.finish()
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertNull(vm.uiState.value.step)

        tips.reset()
        advanceUntilIdle()
        assertEquals(TipStep.AddPlant, vm.uiState.value.step)
        assertTrue(vm.uiState.value.stepAlreadyDone)

        vm.onNext()
        advanceUntilIdle()
        assertEquals(TipStep.Reminder, vm.uiState.value.step)
        assertFalse(vm.uiState.value.stepAlreadyDone)
    }

    @Test
    fun markingAJobDoneMovesPastTodaysList() = runTest {
        store.seedSmallGarden()
        val auth = TestAuthRepository()
        val garden = testGarden(store, auth)
        tips.reset()
        tips.markDone(TipStep.AddPlant)
        tips.markDone(TipStep.Reminder)
        val vm = viewModel(auth)
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertEquals(TipStep.TodayList, vm.uiState.value.step)
        assertFalse(vm.uiState.value.stepAlreadyDone)

        garden.markDone(garden.observeTodayTasks().first().first { !it.isDone })
        advanceUntilIdle()
        assertEquals(TipStep.HealthCheck, vm.uiState.value.step)
    }
}
