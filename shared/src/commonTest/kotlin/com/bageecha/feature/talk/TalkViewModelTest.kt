package com.bageecha.feature.talk

import com.bageecha.feature.assistant.domain.ChatTurn
import com.bageecha.feature.assistant.domain.PlantChatPrompt
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.talk.presentation.TalkViewModel
import com.bageecha.testing.FakeChat
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TalkViewModelTest : MainDispatcherTest() {
    private val garden = testGarden(InMemoryDocumentStore().apply { seedSmallGarden() }, TestAuthRepository())
    private val settings = StoredSettingsRepository(MemoryKeyValueStore())

    private fun talk(chat: FakeChat = FakeChat()) = TalkViewModel("rose", chat, garden, settings)

    @Test
    fun showsThePlantAndStartsEmpty() = runTest {
        val vm = talk()
        advanceUntilIdle()
        assertEquals("Desi rose", vm.uiState.value.plantName)
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun askingShowsTheAnswerAsItStreams() = runTest {
        val vm = talk()
        advanceUntilIdle()
        vm.onAsk("When should I water it?")
        assertTrue(vm.uiState.value.isTyping)
        advanceUntilIdle()

        val messages = vm.uiState.value.messages
        assertEquals(2, messages.size)
        assertTrue(messages.first().fromOwner)
        assertFalse(messages.last().fromOwner)
        assertEquals("Water it in the morning.", messages.last().text)
        assertNull(messages.last().reminderSet)
        assertFalse(vm.uiState.value.isTyping)
    }

    @Test
    fun thePlantAndTheAppLanguageGoWithTheQuestion() = runTest {
        settings.setLanguage(AppLanguage.Marathi)
        val chat = FakeChat()
        val vm = talk(chat)
        advanceUntilIdle()
        vm.onAsk("Why black spots?")
        advanceUntilIdle()

        val (instructions, turns) = chat.requests.single()
        assertTrue("Desi rose" in instructions)
        assertTrue("Front garden" in instructions)
        assertTrue("Black spots" in instructions)
        assertTrue("\"mr\"" in instructions)
        assertEquals(listOf(ChatTurn(fromOwner = true, text = "Why black spots?")), turns)
    }

    @Test
    fun theConversationSoFarGoesAlong() = runTest {
        val chat = FakeChat { turns -> "Answer ${turns.size}" }
        val vm = talk(chat)
        advanceUntilIdle()
        vm.onAsk("First?")
        advanceUntilIdle()
        vm.onAsk("Second?")
        advanceUntilIdle()

        val turns = chat.requests.last().second
        assertEquals(
            listOf(
                ChatTurn(fromOwner = true, text = "First?"),
                ChatTurn(fromOwner = false, text = "Answer 1"),
                ChatTurn(fromOwner = true, text = "Second?"),
            ),
            turns,
        )
        assertEquals("Answer 3", vm.uiState.value.messages.last().text)
    }

    @Test
    fun aFailedAnswerShowsAFailureThatCanBeTriedAgain() = runTest {
        var online = false
        val chat = FakeChat { if (online) "Prune it." else error("offline") }
        val vm = talk(chat)
        advanceUntilIdle()
        vm.onAsk("Should I prune?")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.messages.last().failed)
        assertFalse(vm.uiState.value.isTyping)

        online = true
        vm.onRetry()
        advanceUntilIdle()
        val messages = vm.uiState.value.messages
        assertEquals(2, messages.size)
        assertTrue(messages.none { it.failed })
        assertEquals("Prune it.", messages.last().text)
        assertEquals(listOf(ChatTurn(true, "Should I prune?")), chat.requests.last().second)
    }

    @Test
    fun anAnswerThatBreaksOffKeepsItsWordsAndCanBeTriedAgain() = runTest {
        val chat = FakeChat()
        chat.breakOffAfterFirstPiece = true
        val vm = talk(chat)
        advanceUntilIdle()
        vm.onAsk("When should I water it?")
        advanceUntilIdle()

        val messages = vm.uiState.value.messages
        assertEquals(3, messages.size)
        assertEquals("Water it in", messages[1].text)
        assertTrue(messages[1].cutShort)
        assertTrue(messages[2].failed)
        assertFalse(vm.uiState.value.isTyping)

        chat.breakOffAfterFirstPiece = false
        vm.onRetry()
        advanceUntilIdle()
        val retried = vm.uiState.value.messages
        assertEquals(2, retried.size)
        assertEquals("Water it in the morning.", retried.last().text)
        assertTrue(retried.none { it.failed || it.cutShort })
        assertEquals(listOf(ChatTurn(true, "When should I water it?")), chat.requests.last().second)
    }

    @Test
    fun typedQuestionsAreSentAndTheDraftCleared() = runTest {
        val chat = FakeChat()
        val vm = talk(chat)
        advanceUntilIdle()
        vm.onSend()
        assertTrue(chat.requests.isEmpty())

        vm.onDraftChanged("  Is this a fungus?  ")
        vm.onSend()
        assertEquals("", vm.uiState.value.draft)
        advanceUntilIdle()
        assertEquals("Is this a fungus?", vm.uiState.value.messages.first().text)
    }

    @Test
    fun spokenWordsAreAskedWhenListeningEnds() = runTest {
        val chat = FakeChat()
        val vm = talk(chat)
        advanceUntilIdle()
        vm.onListeningStarted()
        vm.onHeard("Why are the leaves")
        assertTrue(vm.uiState.value.isListening)
        assertEquals("Why are the leaves", vm.uiState.value.heard)

        vm.onSpeechDone("Why are the leaves yellow?")
        assertFalse(vm.uiState.value.isListening)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.messages.any { it.fromOwner && it.text == "Why are the leaves yellow?" })

        vm.onListeningStarted()
        vm.onSpeechDone(null)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isListening)
        assertEquals(1, chat.requests.size)
    }

    @Test
    fun theConversationStartsWithTheOwnerAndTakesTurns() {
        val turns = PlantChatPrompt.conversation(
            listOf(
                ChatTurn(false, "Hello"),
                ChatTurn(true, "First?"),
                ChatTurn(true, "Second?"),
                ChatTurn(false, ""),
            ),
        )
        assertEquals(listOf(ChatTurn(true, "First?\nSecond?")), turns)
    }
}
