package com.bageecha.feature.bed.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.bed.presentation.BedViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun BedRoute(
    bedId: String,
    onBack: () -> Unit,
    onOpenPlant: (String) -> Unit,
    onAddPlant: () -> Unit,
    viewModel: BedViewModel = koinViewModel { parametersOf(bedId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.deleted.collect { onBack() } }
    BedScreen(
        state = state,
        onBack = onBack,
        onOpenPlant = onOpenPlant,
        onAddPlant = onAddPlant,
        onRetry = viewModel::onRetry,
        actions = BedActions(
            onAskRename = viewModel::onAskRename,
            onNameChange = viewModel::onNameChange,
            onSaveName = viewModel::onSaveName,
            onAskDelete = viewModel::onAskDelete,
            onConfirmDelete = viewModel::onConfirmDelete,
            onCloseDialog = viewModel::onCloseDialog,
        ),
    )
}
