package com.bageecha.feature.reminders.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.reminders.presentation.RemindersViewModel
import com.bageecha.ui.notifications.askIfNeeded
import com.bageecha.ui.notifications.rememberNotificationPermission
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RemindersRoute(viewModel: RemindersViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val notifications = rememberNotificationPermission()
    RemindersScreen(
        state = state,
        onDaySelected = viewModel::onDaySelected,
        onToggle = viewModel::onToggle,
        onEdit = viewModel::onEdit,
        onOpenSheet = viewModel::onOpenSheet,
        onCloseSheet = viewModel::onCloseSheet,
        onDraftChanged = viewModel::onDraftChanged,
        onSave = {
            viewModel.onSave()
            // A saved reminder is the moment to ask the phone to let it show.
            notifications.askIfNeeded()
        },
        onDelete = viewModel::onDelete,
        onRetry = viewModel::onRetry,
        notificationsBlocked = !notifications.isGranted,
        onTurnOnNotifications = {
            if (notifications.canAskPhone) notifications.request() else notifications.openSettings()
        },
    )
}
