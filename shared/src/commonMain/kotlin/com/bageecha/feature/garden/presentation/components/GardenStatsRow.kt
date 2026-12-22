@file:Suppress("MagicNumber")

package com.bageecha.feature.garden.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.GardenStats
import com.bageecha.resources.Res
import com.bageecha.resources.garden_stat_beds
import com.bageecha.resources.garden_stat_need_care
import com.bageecha.resources.garden_stat_plants
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** Plants, beds and how many need care, counting up when the screen opens. */
@Composable
fun GardenStatsRow(
    stats: GardenStats,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
        StatTile(
            stats.plants,
            stringResource(Res.string.garden_stat_plants),
            ForestFill,
            Color.White,
            Color(0xFFB9D7C4),
            Modifier.weight(1f),
        )
        StatTile(
            stats.beds,
            stringResource(Res.string.garden_stat_beds),
            Card,
            Forest,
            InkSoft,
            Modifier.weight(1f),
        )
        StatTile(
            stats.needCare,
            stringResource(Res.string.garden_stat_need_care),
            CareWash,
            CareInk,
            CareInk,
            Modifier.weight(1f),
        )
    }
}

@Suppress("LongParameterList") // Each tile has its own value, label and three colours.
@Composable
private fun StatTile(
    value: Int,
    label: String,
    background: Color,
    ink: Color,
    sub: Color,
    modifier: Modifier = Modifier,
) {
    val animate = motionEnabled()
    val shown = remember { Animatable(if (animate) 0f else value.toFloat()) }
    LaunchedEffect(value) { shown.animateTo(value.toFloat(), tween(if (animate) 1_200 else 0, 200)) }
    Column(
        modifier
            // The number counts up on screen; a screen reader gets the real value straight away.
            .clearAndSetSemantics { contentDescription = "$value $label" }
            .softShadow(Shapes.Tile, 6.dp)
            .background(background, Shapes.Tile)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(shown.value.toInt().toString(), style = MaterialTheme.typography.headlineSmall, color = ink)
        Text(label, style = MaterialTheme.typography.bodySmall, color = sub)
    }
}
