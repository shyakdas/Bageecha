package com.bageecha.feature.plant.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.plant.presentation.PlantDetailViewModel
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
    PlantDetailScreen(
        state = state,
        onBack = onBack,
        onTalk = { onTalk(plantId) },
        onToggleStep = viewModel::onToggleStep,
        onToggleRecording = viewModel::onToggleRecording,
    )
}
