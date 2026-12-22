package com.bageecha.feature.talk.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.assistant.domain.CareAssistant
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.model.PlantKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A chat bubble. AI bubbles always carry the AI badge on screen. */
data class ChatMessage(
    val id: Int,
    val fromOwner: Boolean,
    val text: String,
    val reminderSet: String? = null,
)

data class TalkUiState(
    val plantName: String = "",
    val plantKind: PlantKind = PlantKind.Hibiscus,
    val messages: List<ChatMessage> = emptyList(),
    val isTyping: Boolean = false,
    val isListening: Boolean = false,
    val heard: String = "",
    val quickQuestions: List<String> = emptyList(),
    /** False until the plant helper ships; the screen then says it is coming soon. */
    val isAvailable: Boolean = true,
)

class TalkViewModel(
    private val plantId: String,
    private val assistant: CareAssistant?,
    garden: GardenRepository,
    quickQuestions: List<String> = emptyList(),
    private val wordMillis: Long = WORD_MILLIS,
) : ViewModel() {
    private val state = MutableStateFlow(
        TalkUiState(quickQuestions = quickQuestions, isAvailable = assistant != null),
    )
    val uiState: StateFlow<TalkUiState> = state.asStateFlow()
    private var listening: Job? = null

    init {
        viewModelScope.launch {
            val plant = garden.observePlant(plantId).catch { emit(null) }.filterNotNull().first()
            state.update { it.copy(plantName = plant.name, plantKind = plant.kind) }
        }
    }

    fun onAsk(question: String) {
        val assistant = assistant ?: return
        if (state.value.isTyping) return
        state.update { it.copy(messages = it.messages + message(fromOwner = true, text = question), isTyping = true) }
        viewModelScope.launch {
            val answer = assistant.answer(plantId, question)
            val reply = message(fromOwner = false, text = "")
            state.update { it.copy(isTyping = false, messages = it.messages + reply) }
            // Words arrive one by one, the way a streamed answer would.
            val words = answer.text.split(" ")
            for (count in 1..words.size) {
                delay(wordMillis)
                val text = words.take(count).joinToString(" ")
                val reminder = if (count == words.size) answer.reminderSet else null
                state.update { current ->
                    current.copy(
                        messages = current.messages.map {
                            if (it.id ==
                                reply.id
                            ) {
                                it.copy(text = text, reminderSet = reminder)
                            } else {
                                it
                            }
                        },
                    )
                }
            }
        }
    }

    /** First tap starts listening; the second sends what was heard. */
    fun onMicTapped() {
        val assistant = assistant ?: return
        if (state.value.isListening) {
            listening?.cancel()
            val heard = state.value.heard
            state.update { it.copy(isListening = false, heard = "") }
            if (heard.isNotBlank()) onAsk(heard)
        } else {
            state.update { it.copy(isListening = true, heard = "") }
            listening = viewModelScope.launch {
                assistant.listen().collect { words -> state.update { it.copy(heard = words) } }
            }
        }
    }

    private fun message(fromOwner: Boolean, text: String) =
        ChatMessage(id = state.value.messages.size, fromOwner = fromOwner, text = text)

    private companion object {
        const val WORD_MILLIS = 55L
    }
}
