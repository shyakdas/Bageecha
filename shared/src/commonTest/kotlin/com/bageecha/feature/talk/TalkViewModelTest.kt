package com.bageecha.feature.talk

import com.bageecha.feature.assistant.data.FakeCareAssistant
import com.bageecha.feature.garden.data.FakeGardenRepository
import com.bageecha.feature.talk.presentation.TalkViewModel
import com.bageecha.testing.MainDispatcherTest
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TalkViewModelTest : MainDispatcherTest() {
    private fun viewModel() = TalkViewModel(
        plantId = "hibiscus",
        assistant = FakeCareAssistant(),
        garden = FakeGardenRepository(),
        firstQuestion = "Why?",
        firstAnswer = "Water.",
    )

    @Test
    fun opensOnTheFirstQuestion() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals("Hibiscus", vm.uiState.value.plantName)
        assertEquals(listOf(true, false), vm.uiState.value.messages.map { it.fromOwner })
    }

    @Test
    fun askingStreamsTheAnswerAndSetsTheReminder() = runTest {
        val vm = viewModel()
        vm.onAsk("Remind me")
        assertTrue(vm.uiState.value.isTyping)
        advanceUntilIdle()

        val last = vm.uiState.value.messages.last()
        assertFalse(last.fromOwner)
        assertTrue(last.text.startsWith("Done."))
        assertEquals("Thu 7:00 AM", last.reminderSet)
        assertEquals(4, vm.uiState.value.messages.size)
    }

    @Test
    fun micListensThenSends() = runTest {
        val vm = viewModel()
        vm.onMicTapped()
        advanceUntilIdle()
        assertEquals(FakeCareAssistant.SpokenQuestion, vm.uiState.value.heard)

        vm.onMicTapped()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isListening)
        assertTrue(vm.uiState.value.messages.any { it.fromOwner && it.text == FakeCareAssistant.SpokenQuestion })
    }
}
