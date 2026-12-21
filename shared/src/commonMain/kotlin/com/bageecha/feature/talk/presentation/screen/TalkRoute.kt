package com.bageecha.feature.talk.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.talk.presentation.TalkViewModel
import com.bageecha.resources.Res
import com.bageecha.resources.talk_first_answer
import com.bageecha.resources.talk_first_question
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
    TalkScreen(
        state = state,
        onBack = onBack,
        onAsk = viewModel::onAsk,
        onMicTapped = viewModel::onMicTapped,
    )
}

/** The chat opens on the question that brought the owner here, as in the prototype. */
@Composable
private fun talkViewModel(plantId: String): TalkViewModel {
    val question = stringResource(Res.string.talk_first_question)
    val answer = stringResource(Res.string.talk_first_answer)
    return koinViewModel { parametersOf(plantId, question, answer) }
}
