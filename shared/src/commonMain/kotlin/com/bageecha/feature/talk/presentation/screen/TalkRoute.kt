package com.bageecha.feature.talk.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.talk.presentation.TalkViewModel
import com.bageecha.resources.Res
import com.bageecha.resources.talk_quick_fungus
import com.bageecha.resources.talk_quick_remind
import com.bageecha.resources.talk_quick_steps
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
    val canTalk = remember(speech, state.languageTag) { speech?.canListen(state.languageTag) == true }
    // Leaving the screen stops the microphone.
    DisposableEffect(speech) { onDispose { speech?.stop() } }
    TalkScreen(
        state = state,
        canTalk = canTalk,
        onBack = onBack,
        onAsk = { viewModel.onAsk(it) },
        onDraftChanged = viewModel::onDraftChanged,
        onSend = viewModel::onSend,
        onRetry = viewModel::onRetry,
        onMicTapped = {
            when {
                speech == null -> Unit

                state.isListening -> {
                    // Stopping hands back what was heard first; then make sure listening is over.
                    speech.stop()
                    viewModel.onSpeechDone(null)
                }

                else -> {
                    viewModel.onListeningStarted()
                    speech.start(state.languageTag, viewModel::onHeard, viewModel::onSpeechDone)
                }
            }
        },
    )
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
