package com.bageecha.feature.talk.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.talk.presentation.TalkViewModel
import com.bageecha.resources.Res
import com.bageecha.resources.talk_photo_question
import com.bageecha.resources.talk_quick_fungus
import com.bageecha.resources.talk_quick_remind
import com.bageecha.resources.talk_quick_steps
import com.bageecha.ui.photo.rememberTakePhoto
import com.bageecha.ui.speech.SpeechToText
import com.bageecha.ui.speech.rememberSpeechToText
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun TalkRoute(
    plantId: String,
    onBack: () -> Unit,
    viewModel: TalkViewModel = talkViewModel(plantId),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val speech = rememberSpeechToText()
    // The languages this phone can turn speech into text in; the mic listens for the owner's pick.
    val speechLanguages = remember(speech) { AppLanguage.entries.filter { speech?.canListen(it.tag) == true } }
    val listensFor = state.speechLanguage.takeIf { it in speechLanguages }
        ?: AppLanguage.entries.firstOrNull { it.tag == state.languageTag && it in speechLanguages }
        ?: speechLanguages.firstOrNull()
    val canTalk = listensFor != null
    // Leaving the screen stops the microphone.
    DisposableEffect(speech) { onDispose { speech?.stop() } }
    val photoQuestion = stringResource(Res.string.talk_photo_question)
    val fungusQuestion = stringResource(Res.string.talk_quick_fungus)
    // A ready question about how the plant looks waits for a photo, then goes with it.
    var askAfterPhoto by remember { mutableStateOf<String?>(null) }
    val takePhoto = rememberTakePhoto { photo ->
        viewModel.onPhotoPicked(photo)
        askAfterPhoto?.let { viewModel.onAsk(it) }
        askAfterPhoto = null
    }
    TalkScreen(
        state = state.copy(speechLanguage = listensFor ?: state.speechLanguage),
        canTalk = canTalk,
        onBack = onBack,
        onAsk = { question ->
            if (question == fungusQuestion && state.attachedPhoto == null) {
                askAfterPhoto = question
                takePhoto()
            } else {
                viewModel.onAsk(question)
            }
        },
        onDraftChanged = viewModel::onDraftChanged,
        onSend = { viewModel.onSend(photoQuestion) },
        onRetry = viewModel::onRetry,
        onMicTapped = { listensFor?.let { language -> speech?.toggle(language, state.isListening, viewModel) } },
        onAddPhoto = {
            askAfterPhoto = null
            takePhoto()
        },
        onRemovePhoto = viewModel::onRemovePhoto,
        speechLanguages = speechLanguages,
        onSpeechLanguagePicked = viewModel::onSpeechLanguagePicked,
    )
}

/** Starts listening for [language], or, while [listening], stops and asks what was heard. */
private fun SpeechToText.toggle(language: AppLanguage, listening: Boolean, viewModel: TalkViewModel) {
    if (listening) {
        // Stopping hands back what was heard first; then make sure listening is over.
        stop()
        viewModel.onSpeechDone(null)
    } else {
        viewModel.onListeningStarted()
        start(language.tag, viewModel::onHeard, viewModel::onSpeechDone)
    }
}

/** Ready questions the owner can tap instead of typing. */
@Composable
private fun talkViewModel(plantId: String): TalkViewModel {
    val questions = listOf(
        stringResource(Res.string.talk_quick_steps),
        stringResource(Res.string.talk_quick_remind),
        stringResource(Res.string.talk_quick_fungus),
    )
    return koinViewModel { parametersOf(plantId, questions) }
}
