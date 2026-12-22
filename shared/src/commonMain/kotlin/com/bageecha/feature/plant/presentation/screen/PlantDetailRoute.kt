package com.bageecha.feature.plant.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.plant.presentation.PlantDetailViewModel
import com.bageecha.ui.photo.rememberTakePhoto
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun PlantDetailRoute(
    plantId: String,
    onBack: () -> Unit,
    onTalk: (String) -> Unit,
    viewModel: PlantDetailViewModel = koinViewModel { parametersOf(plantId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.deleted.collect { onBack() } }
    val takePhoto = rememberTakePhoto(viewModel::onPhotoTaken)
    PlantDetailScreen(
        state = state,
        onBack = onBack,
        onTalk = { onTalk(plantId) },
        onToggleStep = viewModel::onToggleStep,
        onRetry = viewModel::onRetry,
        onAskDelete = viewModel::onAskDelete,
        onCancelDelete = viewModel::onCancelDelete,
        onConfirmDelete = viewModel::onConfirmDelete,
        onTakePhoto = takePhoto,
        onRemovePhoto = viewModel::onRemovePhoto,
        onAskRename = viewModel::onAskRename,
        onRenameDraft = viewModel::onRenameDraft,
        onSaveRename = viewModel::onSaveRename,
    )
}
