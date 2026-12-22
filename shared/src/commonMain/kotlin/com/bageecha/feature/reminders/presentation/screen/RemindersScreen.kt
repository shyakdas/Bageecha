@file:Suppress("MagicNumber")

package com.bageecha.feature.reminders.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bageecha.core.format.DateFormats
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.presentation.NewReminderDraft
import com.bageecha.feature.reminders.presentation.RemindersUiState
import com.bageecha.feature.reminders.presentation.components.DayStrip
import com.bageecha.feature.reminders.presentation.components.NewReminderSheet
import com.bageecha.feature.reminders.presentation.components.ReminderRow
import com.bageecha.feature.tips.domain.TipId
import com.bageecha.feature.tips.presentation.coachTarget
import com.bageecha.resources.Res
import com.bageecha.resources.reminders_add
import com.bageecha.resources.reminders_empty
import com.bageecha.resources.reminders_none_body
import com.bageecha.resources.reminders_none_title
import com.bageecha.resources.reminders_on_day
import com.bageecha.resources.reminders_on_today
import com.bageecha.resources.reminders_title
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.LoadFailedPanel
import com.bageecha.ui.components.NotificationsOffNote
import com.bageecha.ui.components.Skeleton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.StateIcon
import com.bageecha.ui.components.StatePanel
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.locale.LocalDateNames
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/**
 * Every reminder for the picked day, with a sheet to add one, and a note when the phone keeps
 * Bageecha's notifications off.
 */
@Composable
fun RemindersScreen(
    state: RemindersUiState,
    onDaySelected: (Int) -> Unit,
    onToggle: (Reminder) -> Unit,
    onEdit: (Reminder) -> Unit,
    onOpenSheet: () -> Unit,
    onCloseSheet: () -> Unit,
    onDraftChanged: (NewReminderDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit = {},
    onRetry: () -> Unit = {},
    // The phone has Bageecha's notifications off, so the reminders would stay silent.
    notificationsBlocked: Boolean = false,
    onTurnOnNotifications: () -> Unit = {},
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Paper).statusBarsPadding(),
        contentPadding = PaddingValues(
            start = Dimens.ScreenPadding,
            end = Dimens.ScreenPadding,
            top = Dimens.Gap12,
            bottom = Dimens.BottomBarClearance + Dimens.Gap16,
        ),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        item(key = "header") { RemindersHeader(state, onOpenSheet, Modifier.riseIn(0)) }
        item(key = "days") { DayStrip(state.days, state.selectedDay, onDaySelected, Modifier.riseIn(1)) }
        when {
            state.loadFailed -> item(key = "failed") {
                LoadFailedPanel(onRetry, null, Modifier.padding(top = Dimens.Gap24))
            }

            state.isLoading -> items(3, key = { "loading-$it" }) {
                Skeleton(Modifier.fillMaxWidth().height(72.dp), shape = Shapes.Tile)
            }

            !state.hasAny -> item(key = "none") { NoRemindersPanel(onOpenSheet) }
        }
        if (notificationsBlocked && state.hasAny) {
            item(key = "notifications-off") { NotificationsOffCard(onTurnOnNotifications) }
        }
        if (state.isDayEmpty) {
            item(key = "empty") {
                Text(
                    stringResource(Res.string.reminders_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.Gap32),
                )
            }
        }
        items(state.reminders, key = { it.id }) { reminder ->
            ReminderRow(reminder, { onToggle(reminder) }, { onEdit(reminder) }, Modifier.animateItem())
        }
    }
    if (state.showSheet) {
        NewReminderSheet(
            draft = state.draft,
            bedNames = state.bedNames,
            onDraftChanged = onDraftChanged,
            onSave = onSave,
            onDelete = onDelete,
            onDismiss = onCloseSheet,
        )
    }
}

@Composable
private fun NoRemindersPanel(onAdd: () -> Unit) {
    StatePanel(
        title = stringResource(Res.string.reminders_none_title),
        body = stringResource(Res.string.reminders_none_body),
        modifier = Modifier.padding(top = Dimens.Gap24),
        primaryLabel = stringResource(Res.string.reminders_add),
        onPrimary = onAdd,
        primaryIcon = Icons.Rounded.Add,
    ) { StateIcon(Icons.Rounded.NotificationsNone) }
}

@Composable
private fun NotificationsOffCard(onTurnOn: () -> Unit) {
    SoftCard(Modifier.fillMaxWidth(), contentPadding = Dimens.Gap12) {
        NotificationsOffNote(onTurnOn)
    }
}

@Composable
private fun RemindersHeader(
    state: RemindersUiState,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.reminders_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Forest,
                modifier = Modifier.asHeading(),
            )
            val summary = if (state.selectedDay == 0) {
                stringResource(Res.string.reminders_on_today, state.onCount)
            } else {
                val names = LocalDateNames.current
                val day = state.days.getOrNull(state.selectedDay)?.let { DateFormats.shortDay(it, names) }.orEmpty()
                stringResource(Res.string.reminders_on_day, state.onCount, day)
            }
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
        }
        val addLabel = stringResource(Res.string.reminders_add)
        Surface(
            onClick = onAdd,
            shape = Shapes.Small,
            color = Lime,
            modifier = Modifier
                .size(48.dp)
                .softShadow(Shapes.Small, 6.dp)
                .semantics { contentDescription = addLabel }
                .coachTarget(TipId.AddReminder, onAdd),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = OnLime)
            }
        }
    }
}
