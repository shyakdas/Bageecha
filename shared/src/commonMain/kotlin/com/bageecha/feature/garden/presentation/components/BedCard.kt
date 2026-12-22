@file:Suppress("MagicNumber")

package com.bageecha.feature.garden.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.resources.Res
import com.bageecha.resources.garden_health
import com.bageecha.resources.garden_need_care_count
import com.bageecha.resources.garden_plants_count
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.components.tone
import com.bageecha.ui.theme.Care
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** A bed in the garden grid: its plant drawing, size, care count and health bar. */
@Composable
fun BedCard(
    bed: Bed,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.softShadow(Shapes.Card),
        shape = Shapes.Card,
        color = Color.White,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier.fillMaxWidth().height(110.dp).background(bed.kind.tone, Shapes.Tile),
                contentAlignment = Alignment.Center,
            ) {
                PlantArt(bed.kind, size = 96.dp)
                if (bed.needCare > 0) {
                    Text(
                        stringResource(Res.string.garden_need_care_count, bed.needCare),
                        style = MaterialTheme.typography.labelSmall,
                        color = CareInk,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(CareWash, Shapes.Pill)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(bed.name, style = MaterialTheme.typography.titleSmall, color = Forest)
            Text(
                stringResource(Res.string.garden_plants_count, bed.plantCount),
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft,
            )
            bed.healthPercent?.let { health ->
                val healthLabel = stringResource(Res.string.garden_health, health)
                HealthBar(health, Modifier.semantics { contentDescription = healthLabel })
            }
        }
    }
}

@Composable
private fun HealthBar(
    percent: Int,
    modifier: Modifier = Modifier,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fraction by animateFloatAsState(if (shown) percent / 100f else 0f, tween(900, 300), label = "bedHealth")
    Box(modifier.fillMaxWidth().height(6.dp).background(LeafWash, Shapes.Pill)) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .background(if (percent < HEALTHY) Care else Leaf, Shapes.Pill),
        )
    }
}

private const val HEALTHY = 80
