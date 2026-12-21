package com.bageecha.ui.components

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.SwitchOff

/** The green on/off switch used for reminders and notifications. */
@Composable
fun BageechaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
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
