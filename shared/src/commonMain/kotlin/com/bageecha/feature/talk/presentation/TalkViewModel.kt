package com.bageecha.feature.talk.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.feature.assistant.domain.ChatTurn
import com.bageecha.feature.assistant.domain.PlantChat
import com.bageecha.feature.assistant.domain.PlantChatPrompt
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A chat bubble. AI bubbles always carry the AI badge on screen; a [failed] bubble says the helper
 * couldn't answer and offers to try again.
 */
data class ChatMessage(
    val id: Int,
    val fromOwner: Boolean,
    val text: String,
    val reminderSet: String? = null,
    val failed: Boolean = false,
)

data class TalkUiState(
    val plantName: String = "",
    val plantKind: PlantKind = PlantKind.Hibiscus,
    val messages: List<ChatMessage> = emptyList(),
    /** What the owner is typing. */
    val draft: String = "",
    val isTyping: Boolean = false,
    val isListening: Boolean = false,
    val heard: String = "",
    val quickQuestions: List<String> = emptyList(),
    /** The app language, for speech to text. */
    val languageTag: String = "en",
)

/** The plant helper chat: Gemini answers questions about one plant, in the app's language. */
@Suppress("LongParameterList") // Defaults keep the tests short; Koin passes every dependency.
class TalkViewModel(
    private val plantId: String,
    private val chat: PlantChat,
    garden: GardenRepository,
    private val settings: SettingsRepository,
    quickQuestions: List<String> = emptyList(),
    private val wordMillis: Long = WORD_MILLIS,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val state = MutableStateFlow(
        TalkUiState(quickQuestions = quickQuestions, languageTag = settings.settings.value.language.tag),
    )
    val uiState: StateFlow<TalkUiState> = state.asStateFlow()
    private var plant: Plant? = null
    private var answering: Job? = null
    private var nextId = 0

    init {
        viewModelScope.launch {
            garden.observePlant(plantId).catch { emit(null) }.filterNotNull().collect { loaded ->
                plant = loaded
                state.update { it.copy(plantName = loaded.name, plantKind = loaded.kind) }
            }
        }
        viewModelScope.launch {
            settings.settings.collect { app -> state.update { it.copy(languageTag = app.language.tag) } }
        }
    }

    fun onDraftChanged(text: String) = state.update { it.copy(draft = text.take(MAX_QUESTION_LENGTH)) }

    /** Sends what the owner typed. */
    fun onSend() {
        if (onAsk(state.value.draft)) {
            analytics.logEvent(AnalyticsEvent.PlantQuestionAsked(input = "typed"))
            state.update { it.copy(draft = "") }
        }
    }

    /** Asks [question]; returns false when there is nothing to ask or an answer is still coming. */
    fun onAsk(question: String): Boolean {
        val text = question.trim()
        if (text.isEmpty() || answering?.isActive == true) return false
        // A new question replaces any "couldn't answer" bubble; the earlier question still goes along.
        val asked = bubble(fromOwner = true, text = text)
        state.update { current -> current.copy(messages = current.messages.filterNot { it.failed } + asked) }
        answer()
        return true
    }

    /** Asks the last question again after the helper couldn't answer it. */
    fun onRetry() {
        if (answering?.isActive == true) return
        state.update { current -> current.copy(messages = current.messages.filterNot { it.failed }) }
        if (state.value.messages.lastOrNull()?.fromOwner == true) answer()
    }

    /** Speech to text has started listening. */
    fun onListeningStarted() = state.update { it.copy(isListening = true, heard = "") }

    /** The words heard so far, where the phone shows them while the owner speaks. */
    fun onHeard(words: String) = state.update { if (it.isListening) it.copy(heard = words) else it }

    /** Speech to text finished or was stopped: what was said is asked, if anything. */
    fun onSpeechDone(words: String?) {
        state.update { it.copy(isListening = false, heard = "") }
        if (!words.isNullOrBlank() && onAsk(words)) {
            analytics.logEvent(AnalyticsEvent.PlantQuestionAsked(input = "voice"))
        }
    }

    private fun answer() {
        val turns = PlantChatPrompt.conversation(
            state.value.messages.filterNot { it.failed }.map { ChatTurn(fromOwner = it.fromOwner, text = it.text) },
        )
        val instructions = PlantChatPrompt.instructions(plant, state.value.languageTag)
        state.update { it.copy(isTyping = true) }
        answering = viewModelScope.launch {
            val reply = runCatching { chat.reply(instructions, turns) }.getOrNull()?.trim()
            ensureActive()
            if (reply.isNullOrEmpty()) {
                val failed = bubble(fromOwner = false, failed = true)
                state.update { it.copy(isTyping = false, messages = it.messages + failed) }
            } else {
                reveal(reply)
            }
        }
    }

    /** Words appear one by one, the way a streamed answer would. */
    private suspend fun reveal(answer: String) {
        val shown = bubble(fromOwner = false)
        state.update { it.copy(isTyping = false, messages = it.messages + shown) }
        val words = answer.split(" ")
        for (count in 1..words.size) {
            delay(wordMillis)
            val text = words.take(count).joinToString(" ")
            state.update { current ->
                current.copy(messages = current.messages.map { if (it.id == shown.id) it.copy(text = text) else it })
            }
        }
    }

    private fun bubble(fromOwner: Boolean, text: String = "", failed: Boolean = false) =
        ChatMessage(id = nextId++, fromOwner = fromOwner, text = text, failed = failed)

    private companion object {
        const val WORD_MILLIS = 55L
        const val MAX_QUESTION_LENGTH = 500
    }
}
