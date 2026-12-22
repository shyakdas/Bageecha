package com.bageecha.feature.scan.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.scan.presentation.ScanViewModel
import com.bageecha.ui.photo.rememberTakePhoto
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ScanRoute(
    onClose: () -> Unit,
    onSeeWhatToDo: (String) -> Unit,
    onAsk: (String) -> Unit,
    viewModel: ScanViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val takePhoto = rememberTakePhoto(viewModel::onPhotoTaken)
    ScanScreen(
        state = state,
        onClose = onClose,
        onTakePhoto = takePhoto,
        onRetry = viewModel::onRetry,
        onPlantPicked = viewModel::onPlantPicked,
        onSeeWhatToDo = onSeeWhatToDo,
        onAsk = onAsk,
    )
}
