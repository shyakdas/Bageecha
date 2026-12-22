package com.bageecha.feature.bed.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.bageecha.feature.bed.presentation.BedDialog
import com.bageecha.feature.bed.presentation.BedUiState
import com.bageecha.feature.bed.presentation.screen.BedActions
import com.bageecha.resources.Res
import com.bageecha.resources.bed_cancel
import com.bageecha.resources.bed_delete
import com.bageecha.resources.bed_delete_body_empty
import com.bageecha.resources.bed_delete_body_plants
import com.bageecha.resources.bed_delete_confirm
import com.bageecha.resources.bed_delete_title
import com.bageecha.resources.bed_rename
import com.bageecha.resources.bed_rename_label
import com.bageecha.resources.bed_rename_save
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Danger
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import org.jetbrains.compose.resources.stringResource

/** Rename and Delete, side by side under the bed's plants. */
@Composable
fun BedEditButtons(
    actions: BedActions,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12)) {
        SecondaryButton(onClick = actions.onAskRename, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
            Text(stringResource(Res.string.bed_rename), maxLines = 1)
        }
        SecondaryButton(onClick = actions.onAskDelete, contentColor = Danger, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
            Text(stringResource(Res.string.bed_delete), maxLines = 1)
        }
    }
}

/** The rename box or the delete check, whichever is open. */
@Composable
fun BedDialogs(
    state: BedUiState,
    bedName: String,
    plantCount: Int,
    actions: BedActions,
) {
    when (state.dialog) {
        BedDialog.Rename -> RenameDialog(state, actions)
        BedDialog.Delete -> DeleteDialog(bedName, plantCount, actions)
        null -> Unit
    }
}

@Composable
private fun RenameDialog(
    state: BedUiState,
    actions: BedActions,
) {
    AlertDialog(
        onDismissRequest = actions.onCloseDialog,
        containerColor = Card,
        title = { Text(stringResource(Res.string.bed_rename), color = Forest) },
        text = {
            OutlinedTextField(
                value = state.nameDraft,
                onValueChange = actions.onNameChange,
                label = { Text(stringResource(Res.string.bed_rename_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { if (state.canSaveName) actions.onSaveName() }),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = actions.onSaveName, enabled = state.canSaveName) {
                Text(stringResource(Res.string.bed_rename_save), color = if (state.canSaveName) Forest else InkSoft)
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onCloseDialog) {
                Text(stringResource(Res.string.bed_cancel), color = Forest)
            }
        },
    )
}

@Composable
private fun DeleteDialog(
    bedName: String,
    plantCount: Int,
    actions: BedActions,
) {
    AlertDialog(
        onDismissRequest = actions.onCloseDialog,
        containerColor = Card,
        title = { Text(stringResource(Res.string.bed_delete_title, bedName), color = Forest) },
        text = {
            val body = if (plantCount > 0) {
                stringResource(Res.string.bed_delete_body_plants, plantCount)
            } else {
                stringResource(Res.string.bed_delete_body_empty)
            }
            Text(body, color = InkSoft)
        },
        confirmButton = {
            TextButton(onClick = actions.onConfirmDelete) {
                Text(stringResource(Res.string.bed_delete_confirm), color = Danger)
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onCloseDialog) {
                Text(stringResource(Res.string.bed_cancel), color = Forest)
            }
        },
    )
}
