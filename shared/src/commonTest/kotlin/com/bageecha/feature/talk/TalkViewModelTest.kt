package com.bageecha.feature.talk

import com.bageecha.feature.talk.presentation.TalkViewModel
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.ScriptedAssistant
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TalkViewModelTest : MainDispatcherTest() {
    private val garden = testGarden(InMemoryDocumentStore().apply { seedSmallGarden() }, TestAuthRepository())

    @Test
    fun showsThePlantAndStartsEmpty() = runTest {
        val vm = TalkViewModel("rose", ScriptedAssistant(), garden)
        advanceUntilIdle()
        assertEquals("Desi rose", vm.uiState.value.plantName)
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun withoutTheHelperNothingIsAsked() = runTest {
        val vm = TalkViewModel("rose", assistant = null, garden = garden)
        vm.onAsk("Why?")
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAvailable)
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun askingStreamsTheAnswerAndSetsTheReminder() = runTest {
        val vm = TalkViewModel("rose", ScriptedAssistant(), garden)
        vm.onAsk("Remind me")
        assertTrue(vm.uiState.value.isTyping)
        advanceUntilIdle()

        val last = vm.uiState.value.messages.last()
        assertFalse(last.fromOwner)
        assertTrue(last.text.startsWith("Done."))
        assertEquals(ScriptedAssistant.REMINDER, last.reminderSet)
        assertEquals(2, vm.uiState.value.messages.size)
    }

    @Test
    fun micListensThenSends() = runTest {
        val vm = TalkViewModel("rose", ScriptedAssistant(), garden)
        vm.onMicTapped()
        advanceUntilIdle()
        assertEquals(ScriptedAssistant.SPOKEN_QUESTION, vm.uiState.value.heard)

        vm.onMicTapped()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isListening)
        assertTrue(vm.uiState.value.messages.any { it.fromOwner && it.text == ScriptedAssistant.SPOKEN_QUESTION })
    }
}
