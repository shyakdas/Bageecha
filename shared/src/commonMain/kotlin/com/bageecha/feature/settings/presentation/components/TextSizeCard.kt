@file:Suppress("MagicNumber")

package com.bageecha.feature.settings.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.settings.domain.TextSize
import com.bageecha.resources.Res
import com.bageecha.resources.settings_preview_body
import com.bageecha.resources.settings_preview_name
import com.bageecha.resources.settings_text_default
import com.bageecha.resources.settings_text_large
import com.bageecha.resources.settings_text_largest
import com.bageecha.resources.settings_text_note
import com.bageecha.resources.settings_text_size
import com.bageecha.resources.settings_text_small
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Line
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import com.bageecha.ui.theme.ToneMoney
import org.jetbrains.compose.resources.stringResource

/** Four text sizes on a slider. The whole app, this preview included, changes as it moves. */
@Composable
fun TextSizeCard(
    textSize: TextSize,
    onTextSize: (TextSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizeName = stringResource(textSize.label)
    val sliderLabel = stringResource(Res.string.settings_text_size)
    SoftCard(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.Gap12)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                sliderLabel,
                style = MaterialTheme.typography.titleMedium,
                color = Forest,
                modifier = Modifier.weight(1f),
            )
            Text(sizeName, style = MaterialTheme.typography.labelMedium, color = Leaf)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10),
        ) {
            Text("Aa", fontSize = 13.sp, color = InkSoft)
            Slider(
                value = TextSize.entries.indexOf(textSize).toFloat(),
                onValueChange = { onTextSize(TextSize.entries[it.toInt().coerceIn(0, TextSize.entries.lastIndex)]) },
                valueRange = 0f..TextSize.entries.lastIndex.toFloat(),
                steps = TextSize.entries.size - 2,
                modifier = Modifier.weight(1f).semantics { contentDescription = sliderLabel },
                colors = SliderDefaults.colors(
                    thumbColor = Forest,
                    activeTrackColor = Leaf,
                    inactiveTrackColor = Line,
                    activeTickColor = LeafWash,
                    inactiveTickColor = InkMuted,
                ),
            )
            Text("Aa", fontSize = 22.sp, color = Forest)
        }
        PreviewRow()
        Text(
            stringResource(Res.string.settings_text_note),
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
        )
    }
}

@Composable
private fun PreviewRow() {
    Row(
        Modifier.fillMaxWidth().background(Paper, Shapes.Tile).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        Box(Modifier.size(52.dp).background(ToneMoney, Shapes.Small), contentAlignment = Alignment.Center) {
            PlantArt(PlantKind.Money, size = 48.dp)
        }
        Column {
            Text(
                stringResource(Res.string.settings_preview_name),
                style = MaterialTheme.typography.titleMedium,
                color = Forest,
            )
            Text(
                stringResource(Res.string.settings_preview_body),
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft,
            )
        }
    }
}

private val TextSize.label
    get() = when (this) {
        TextSize.Small -> Res.string.settings_text_small
        TextSize.Default -> Res.string.settings_text_default
        TextSize.Large -> Res.string.settings_text_large
        TextSize.Largest -> Res.string.settings_text_largest
    }
