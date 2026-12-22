
package com.bageecha.feature.reminders.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bageecha.core.format.DateFormats
import com.bageecha.feature.reminders.domain.ReminderType
import com.bageecha.feature.reminders.presentation.NewReminderDraft
import com.bageecha.feature.reminders.presentation.RemindersViewModel
import com.bageecha.resources.Res
import com.bageecha.resources.reminders_days
import com.bageecha.resources.reminders_delete
import com.bageecha.resources.reminders_edit
import com.bageecha.resources.reminders_new
import com.bageecha.resources.reminders_save
import com.bageecha.resources.reminders_save_changes
import com.bageecha.resources.reminders_what
import com.bageecha.resources.reminders_when
import com.bageecha.resources.reminders_where
import com.bageecha.resources.reminders_whole_garden
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.ChoiceChip
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.locale.LocalDateNames
import com.bageecha.ui.theme.Danger
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.stringResource

/** Pick what, where, when and on which days. Opened on a reminder, it changes or deletes that one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewReminderSheet(
    draft: NewReminderDraft,
    bedNames: List<String>,
    onDraftChanged: (NewReminderDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit = {},
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = Shapes.Sheet,
        containerColor = Paper,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(
                horizontal = Dimens.ScreenPadding,
            ).padding(bottom = Dimens.Gap20),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        ) {
            Text(
                stringResource(if (draft.isEditing) Res.string.reminders_edit else Res.string.reminders_new),
                style = MaterialTheme.typography.headlineSmall,
                color = Forest,
                modifier = Modifier.asHeading(),
            )
            ChipGroup(
                label = stringResource(Res.string.reminders_what),
                options = ReminderType.entries,
                selected = draft.type,
                text = { stringResource(it.style.label) },
                onPick = { onDraftChanged(draft.copy(type = it)) },
            )
            ChipGroup(
                label = stringResource(Res.string.reminders_where),
                options = listOf<String?>(null) + bedNames,
                selected = draft.bedName,
                text = { it ?: stringResource(Res.string.reminders_whole_garden) },
                onPick = { onDraftChanged(draft.copy(bedName = it)) },
            )
            ChipGroup(
                label = stringResource(Res.string.reminders_when),
                options = (RemindersViewModel.TimeOptions + draft.time).distinct().sorted(),
                selected = draft.time,
                text = { DateFormats.time(it, names = LocalDateNames.current) },
                onPick = { onDraftChanged(draft.copy(time = it)) },
            )
            DaysGroup(
                selected = draft.days,
                onChange = { onDraftChanged(draft.copy(days = it)) },
            )
            PrimaryButton(onClick = onSave, enabled = draft.canSave, modifier = Modifier.fillMaxWidth()) {
                val label = if (draft.isEditing) Res.string.reminders_save_changes else Res.string.reminders_save
                Text(stringResource(label))
            }
            if (draft.isEditing) {
                SecondaryButton(onClick = onDelete, contentColor = Danger, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.reminders_delete))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipGroup(
    label: String,
    options: List<T>,
    selected: T,
    text: @Composable (T) -> String,
    onPick: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkSoft)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap8),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap8),
        ) {
            options.forEach { option ->
                ChoiceChip(text = text(option), selected = option == selected, onClick = { onPick(option) })
            }
        }
    }
}

/** Which days it repeats on, Monday first; any mix, at least one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DaysGroup(
    selected: Set<DayOfWeek>,
    onChange: (Set<DayOfWeek>) -> Unit,
) {
    val names = LocalDateNames.current
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(stringResource(Res.string.reminders_days), style = MaterialTheme.typography.labelMedium, color = InkSoft)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap8),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap8),
        ) {
            DayOfWeek.entries.forEach { day ->
                val on = day in selected
                ChoiceChip(
                    text = DateFormats.shortDayName(day, names),
                    selected = on,
                    onClick = { onChange(if (on) selected - day else selected + day) },
                    accessibilityLabel = names.daysFull.getOrElse(day.ordinal) { day.name },
                )
            }
        }
    }
}
