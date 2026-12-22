package com.bageecha.feature.talk.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.talk.presentation.TalkViewModel
import com.bageecha.resources.Res
import com.bageecha.resources.talk_quick_fungus
import com.bageecha.resources.talk_quick_remind
import com.bageecha.resources.talk_quick_steps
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
