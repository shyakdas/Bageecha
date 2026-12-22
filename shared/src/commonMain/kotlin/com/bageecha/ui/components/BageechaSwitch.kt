package com.bageecha.ui.components

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.SwitchOff

/**
 * The green on/off switch used for reminders and notifications.
 *
 * Give it a [label] when it stands alone, so a screen reader says what it turns on. Pass a null
 * [onCheckedChange] when the whole row around it is the toggle (see [switchRow]).
 */
@Composable
fun BageechaSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Leaf,
            checkedBorderColor = Leaf,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = SwitchOff,
            uncheckedBorderColor = SwitchOff,
        ),
    )
}

/**
 * Makes a whole settings row the switch: one big tap target, read as "label, hint, On, Switch".
 * Pair it with a [BageechaSwitch] whose onCheckedChange is null.
 */
fun Modifier.switchRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit): Modifier =
    toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
