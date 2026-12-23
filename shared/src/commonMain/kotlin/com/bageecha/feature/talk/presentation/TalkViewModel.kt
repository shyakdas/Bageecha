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
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.ui.speech.SpeechProblem
import kotlinx.coroutines.Job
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
 * couldn't answer and offers to try again. A [cutShort] answer stopped partway; trying again replaces it.
 */
data class ChatMessage(
    val id: Int,
    val fromOwner: Boolean,
    val text: String,
    val reminderSet: String? = null,
    val failed: Boolean = false,
    val cutShort: Boolean = false,
    /** The photo the owner sent with this question, if any. */
    val photo: ByteArray? = null,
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
    /** The app language: the AI answers in it when the question's language is unclear. */
    val languageTag: String = "en",
    /** The language the mic listens for; the owner can pick another one than the app language. */
    val speechLanguage: AppLanguage = AppLanguage.English,
    /** Why the last try to speak a question didn't work, until the next try. */
    val speechProblem: SpeechProblem? = null,
    /** A photo the owner added, sent with their next question. */
    val attachedPhoto: ByteArray? = null,
)

/** The plant helper chat: Gemini answers questions about one plant, in the app's language. */
// Defaults keep the tests short; Koin passes every dependency. One function per thing the owner can do.
@Suppress("LongParameterList", "TooManyFunctions")
class TalkViewModel(
    private val plantId: String,
    private val chat: PlantChat,
    garden: GardenRepository,
    private val settings: SettingsRepository,
    quickQuestions: List<String> = emptyList(),
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val state = MutableStateFlow(
        TalkUiState(
            quickQuestions = quickQuestions,
            languageTag = settings.settings.value.language.tag,
            speechLanguage = settings.settings.value.listensFor,
        ),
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
            settings.settings.collect { app ->
                state.update { it.copy(languageTag = app.language.tag, speechLanguage = app.listensFor) }
            }
        }
    }

    fun onDraftChanged(text: String) = state.update { it.copy(draft = text.take(MAX_QUESTION_LENGTH)) }

    /**
     * Sends what the owner typed, with the photo they added; a photo with nothing typed asks
     * [photoQuestion] (such as "What's wrong with my plant in this photo?").
     */
    fun onSend(photoQuestion: String = "") {
        val typed = state.value.draft
        val question = typed.ifBlank { if (state.value.attachedPhoto != null) photoQuestion else typed }
        if (onAsk(question)) {
            analytics.logEvent(AnalyticsEvent.PlantQuestionAsked(input = "typed"))
            state.update { it.copy(draft = "") }
        }
    }

    /**
     * Asks [question], with the photo the owner added, if any; returns false when there is nothing to
     * ask or an answer is still coming.
     */
    fun onAsk(question: String): Boolean {
        val text = question.trim()
        if (text.isEmpty() || answering?.isActive == true) return false
        // A new question replaces any "couldn't answer" bubble; the earlier question still goes along.
        val asked = bubble(fromOwner = true, text = text).copy(photo = state.value.attachedPhoto)
        state.update { current ->
            current.copy(
                messages = current.messages.filterNot { it.failed } + asked,
                attachedPhoto = null,
                speechProblem = null,
            )
        }
        answer()
        return true
    }

    /** A photo from Bageecha's camera or the gallery (null if the owner backed out), for the next question. */
    fun onPhotoPicked(photo: ByteArray?) {
        if (photo != null) state.update { it.copy(attachedPhoto = photo) }
    }

    /** Takes the added photo off before it is sent. */
    fun onRemovePhoto() = state.update { it.copy(attachedPhoto = null) }

    /** The owner picked the language they speak to the mic in; it is kept for next time. */
    fun onSpeechLanguagePicked(language: AppLanguage) {
        settings.setSpeechLanguage(language)
        state.update { it.copy(speechLanguage = language, speechProblem = null) }
    }

    /** Asks the last question again after the helper couldn't answer it, or stopped partway. */
    fun onRetry() {
        if (answering?.isActive == true) return
        state.update { current -> current.copy(messages = current.messages.filterNot { it.failed || it.cutShort }) }
        if (state.value.messages.lastOrNull()?.fromOwner == true) answer()
    }

    /** Speech to text has started listening. */
    fun onListeningStarted() = state.update { it.copy(isListening = true, heard = "", speechProblem = null) }

    /** The words heard so far, where the phone shows them while the owner speaks. */
    fun onHeard(words: String) = state.update { if (it.isListening) it.copy(heard = words) else it }

    /**
     * Speech to text finished or was stopped: what was said is asked as it was heard, if anything; a
     * [problem] (no microphone permission, the language isn't on the phone) shows under the chat.
     */
    fun onSpeechDone(words: String?, problem: SpeechProblem? = null) {
        state.update {
            it.copy(isListening = false, heard = "", speechProblem = problem.takeIf { words.isNullOrBlank() })
        }
        if (!words.isNullOrBlank() && onAsk(words)) {
            analytics.logEvent(AnalyticsEvent.PlantQuestionAsked(input = "voice"))
        }
    }

    private fun answer() {
        val turns = PlantChatPrompt.conversation(
            state.value.messages.filterNot { it.failed }.map {
                ChatTurn(fromOwner = it.fromOwner, text = it.text, photoJpeg = it.photo)
            },
        )
        val instructions = PlantChatPrompt.instructions(plant, state.value.languageTag)
        state.update { it.copy(isTyping = true) }
        answering = viewModelScope.launch {
            // The typing dots show until the first words arrive; then the answer grows as Gemini writes it.
            var shown: ChatMessage? = null
            val finished = runCatching {
                chat.replyStream(instructions, turns).collect { soFar ->
                    val text = soFar.trimStart()
                    val next = shown?.copy(text = text) ?: bubble(fromOwner = false, text = text)
                    val isNew = shown == null
                    shown = next
                    state.update { current ->
                        current.copy(
                            isTyping = false,
                            messages = if (isNew) {
                                current.messages + next
                            } else {
                                current.messages.map { if (it.id == next.id) next else it }
                            },
                        )
                    }
                }
            }.isSuccess
            ensureActive()
            finish(shown, finished)
        }
    }

    /**
     * Tidies the answer once the stream ends. With no words, or when it broke off partway, a failed
     * bubble offers to try again; a broken-off answer stays, marked so trying again replaces it.
     */
    private fun finish(shown: ChatMessage?, finished: Boolean) {
        val answer = shown?.let { it.copy(text = it.text.trim(), cutShort = !finished) }
        val failed = if (finished && answer != null) null else bubble(fromOwner = false, failed = true)
        state.update { current ->
            val messages = current.messages.map { if (answer != null && it.id == answer.id) answer else it }
            current.copy(isTyping = false, messages = messages + listOfNotNull(failed))
        }
    }

    private fun bubble(fromOwner: Boolean, text: String = "", failed: Boolean = false) =
        ChatMessage(id = nextId++, fromOwner = fromOwner, text = text, failed = failed)

    private companion object {
        const val MAX_QUESTION_LENGTH = 500
    }
}
