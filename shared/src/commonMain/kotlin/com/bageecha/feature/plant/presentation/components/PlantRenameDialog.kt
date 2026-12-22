package com.bageecha.feature.plant.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.bageecha.resources.Res
import com.bageecha.resources.bed_cancel
import com.bageecha.resources.bed_rename_save
import com.bageecha.resources.plant_rename_label
import com.bageecha.resources.plant_rename_title
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import org.jetbrains.compose.resources.stringResource

/** A box to give the plant a name of the owner's own; Save stays off while it is empty. */
@Composable
fun PlantRenameDialog(
    draft: String,
    onDraftChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val canSave = draft.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Card,
        title = { Text(stringResource(Res.string.plant_rename_title), color = Forest) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                label = { Text(stringResource(Res.string.plant_rename_label)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { if (canSave) onSave() }),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = canSave) {
                Text(stringResource(Res.string.bed_rename_save), color = if (canSave) Forest else InkSoft)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.bed_cancel), color = Forest)
            }
        },
    )
}
