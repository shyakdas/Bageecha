package com.bageecha.feature.addplant.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.addplant.presentation.AddPlantViewModel
import com.bageecha.resources.Res
import com.bageecha.resources.add_default_bed
import com.bageecha.resources.add_default_name
import com.bageecha.resources.add_placeholder_name
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AddPlantRoute(
    onBack: () -> Unit,
    onSeeGarden: () -> Unit,
    viewModel: AddPlantViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultName = stringResource(Res.string.add_default_name)
    val defaultBed = stringResource(Res.string.add_default_bed)
    // "New plant %1$d", for a plant saved before the AI named it; the number is filled in on save.
    val placeholder = stringResource(Res.string.add_placeholder_name)
    AddPlantScreen(
        state = state,
        actions = AddPlantActions(
            onBack = onBack,
            onKindPicked = viewModel::onKindPicked,
            onNameChanged = viewModel::onNameChanged,
            onBedChanged = viewModel::onBedChanged,
            onSunlightPicked = viewModel::onSunlightPicked,
            onFewerDays = viewModel::onFewerDays,
            onMoreDays = viewModel::onMoreDays,
            onFewerFeedDays = viewModel::onFewerFeedDays,
            onMoreFeedDays = viewModel::onMoreFeedDays,
            onSave = { viewModel.onSave(defaultName, defaultBed, placeholder) },
            onSeeGarden = onSeeGarden,
            onPhotoTaken = viewModel::onPhotoTaken,
        ),
    )
}
