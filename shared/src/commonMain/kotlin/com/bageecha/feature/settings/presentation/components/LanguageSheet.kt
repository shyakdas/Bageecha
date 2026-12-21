@file:Suppress("MagicNumber")

package com.bageecha.feature.settings.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.resources.Res
import com.bageecha.resources.settings_language_body
import com.bageecha.resources.settings_language_soon
import com.bageecha.resources.settings_language_title
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Outline
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** The 11 languages, each in its own script with the English name below. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSheet(
    selected: AppLanguage,
    onPick: (AppLanguage) -> Unit,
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
                stringResource(Res.string.settings_language_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Forest,
            )
            Text(
                stringResource(Res.string.settings_language_body),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                stringResource(Res.string.settings_language_soon),
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = Dimens.Gap12),
            )
            LazyColumn(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(Dimens.Gap8),
            ) {
                items(AppLanguage.entries, key = { it.tag }) { language ->
                    LanguageRow(language, language == selected, onClick = { onPick(language) })
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) LeafWash else Color.White, Shapes.Tile)
            .border(if (selected) 2.dp else 1.dp, if (selected) Leaf else Outline, Shapes.Tile)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Dimens.Gap16, vertical = Dimens.Gap12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(language.nativeName, style = MaterialTheme.typography.titleMedium, color = Forest)
            Text(language.englishName, style = MaterialTheme.typography.bodySmall, color = InkSoft)
        }
        if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Leaf)
    }
}
