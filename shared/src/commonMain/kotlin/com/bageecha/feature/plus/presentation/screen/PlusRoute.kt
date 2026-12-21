package com.bageecha.feature.plus.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.plus.presentation.PlusViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlusRoute(
    onBack: () -> Unit,
    viewModel: PlusViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PlusScreen(
        state = state,
        onBack = onBack,
        onPeriodSelected = viewModel::onPeriodSelected,
        onToggleAdvanced = viewModel::onToggleAdvanced,
        onStart = viewModel::onStart,
    )
}
