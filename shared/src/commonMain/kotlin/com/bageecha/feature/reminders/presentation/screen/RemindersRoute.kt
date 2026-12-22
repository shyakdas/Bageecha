package com.bageecha.feature.reminders.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.reminders.presentation.RemindersViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RemindersRoute(viewModel: RemindersViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RemindersScreen(
        state = state,
        onDaySelected = viewModel::onDaySelected,
        onToggle = viewModel::onToggle,
        onEdit = viewModel::onEdit,
        onOpenSheet = viewModel::onOpenSheet,
        onCloseSheet = viewModel::onCloseSheet,
        onDraftChanged = viewModel::onDraftChanged,
        onSave = viewModel::onSave,
        onDelete = viewModel::onDelete,
        onRetry = viewModel::onRetry,
    )
}
