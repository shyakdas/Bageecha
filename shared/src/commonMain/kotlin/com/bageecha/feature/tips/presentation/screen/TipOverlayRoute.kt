package com.bageecha.feature.tips.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.tips.presentation.TipHost
import com.bageecha.feature.tips.presentation.TipsViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TipOverlayRoute(
    host: TipHost,
    viewModel: TipsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TipOverlay(
        state = state,
        host = host,
        onNext = viewModel::onNext,
        onSkip = viewModel::onSkip,
        onTargetUsed = viewModel::onTargetUsed,
    )
}
