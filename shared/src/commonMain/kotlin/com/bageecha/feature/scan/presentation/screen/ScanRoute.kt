package com.bageecha.feature.scan.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.scan.presentation.ScanViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ScanRoute(
    onClose: () -> Unit,
    onSeeWhatToDo: (String) -> Unit,
    onAsk: (String) -> Unit,
    onOpenPlus: () -> Unit,
    viewModel: ScanViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ScanScreen(
        state = state,
        onClose = onClose,
        onModeSelected = viewModel::onModeSelected,
        onCheckAgain = viewModel::onCheckAgain,
        onToggleFlash = viewModel::onToggleFlash,
        onSeeWhatToDo = onSeeWhatToDo,
        onAsk = onAsk,
        onOpenPlus = onOpenPlus,
    )
}
