package com.bageecha.feature.garden.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.garden.presentation.GardenViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GardenRoute(
    onOpenPlant: (String) -> Unit,
    onAddPlant: () -> Unit,
    viewModel: GardenViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GardenScreen(
        state = state,
        onQueryChanged = viewModel::onQueryChanged,
        onFilterSelected = viewModel::onFilterSelected,
        onOpenPlant = onOpenPlant,
        onAddPlant = onAddPlant,
    )
}
