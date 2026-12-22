package com.bageecha.feature.settings.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bageecha.feature.settings.domain.ThemeMode
import com.bageecha.resources.Res
import com.bageecha.resources.settings_theme_body
import com.bageecha.resources.settings_theme_dark
import com.bageecha.resources.settings_theme_light
import com.bageecha.resources.settings_theme_system
import com.bageecha.resources.settings_theme_title
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Outline
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Same as phone, Light or Dark. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSheet(
    selected: ThemeMode,
    onPick: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = Shapes.Sheet,
        containerColor = Paper,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Dimens.ScreenPadding)) {
            Text(
                stringResource(Res.string.settings_theme_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Forest,
                modifier = Modifier.asHeading(),
            )
            Text(
                stringResource(Res.string.settings_theme_body),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft,
                modifier = Modifier.padding(top = 4.dp, bottom = Dimens.Gap12),
            )
            Column(
                modifier = Modifier.selectableGroup().padding(bottom = Dimens.Gap16),
                verticalArrangement = Arrangement.spacedBy(Dimens.Gap8),
            ) {
                ThemeMode.entries.forEach { mode ->
                    ThemeRow(mode, mode == selected, onClick = { onPick(mode) })
                }
            }
        }
    }
}

/** "Same as phone", "Light" or "Dark". */
val ThemeMode.label: StringResource
    get() = when (this) {
        ThemeMode.System -> Res.string.settings_theme_system
        ThemeMode.Light -> Res.string.settings_theme_light
        ThemeMode.Dark -> Res.string.settings_theme_dark
    }

private val ThemeMode.icon: ImageVector
    get() = when (this) {
        ThemeMode.System -> Icons.Rounded.BrightnessAuto
        ThemeMode.Light -> Icons.Rounded.LightMode
        ThemeMode.Dark -> Icons.Rounded.DarkMode
    }

@Composable
private fun ThemeRow(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) LeafWash else Card, Shapes.Tile)
            .border(if (selected) 2.dp else 1.dp, if (selected) Leaf else Outline, Shapes.Tile)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Dimens.Gap16, vertical = Dimens.Gap14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        Icon(mode.icon, contentDescription = null, tint = Forest)
        Text(
            stringResource(mode.label),
            style = MaterialTheme.typography.titleMedium,
            color = Forest,
            modifier = Modifier.weight(1f),
        )
        if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Leaf)
    }
}
