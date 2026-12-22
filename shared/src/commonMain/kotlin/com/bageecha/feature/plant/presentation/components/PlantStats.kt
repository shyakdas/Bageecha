@file:Suppress("MagicNumber")

package com.bageecha.feature.plant.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.resources.Res
import com.bageecha.resources.a11y_health_not_checked
import com.bageecha.resources.plant_health
import com.bageecha.resources.plant_sun
import com.bageecha.resources.plant_water
import com.bageecha.resources.plant_water_daily
import com.bageecha.resources.plant_water_every
import com.bageecha.ui.components.ProgressRing
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.theme.Care
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** Water, sun and health at a glance. */
@Composable
fun PlantStats(
    plant: Plant,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
        val water = if (plant.waterEveryDays == 1) {
            stringResource(Res.string.plant_water_daily)
        } else {
            stringResource(Res.string.plant_water_every, plant.waterEveryDays)
        }
        StatCard(stringResource(Res.string.plant_water), water, Modifier.weight(1f))
        StatCard(stringResource(Res.string.plant_sun), stringResource(plant.sunlight.label), Modifier.weight(1f))
        val health = plant.healthPercent
        val healthLabel = stringResource(Res.string.plant_health)
        val healthSpoken = health?.let { "$it%" } ?: stringResource(Res.string.a11y_health_not_checked)
        SoftCard(
            Modifier
                .weight(1f)
                .height(96.dp)
                .clearAndSetSemantics { contentDescription = "$healthLabel, $healthSpoken" },
            shape = Shapes.Tile,
            contentPadding = 10.dp,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProgressRing(
                    progress = (health ?: 0) / 100f,
                    size = 40.dp,
                    strokeWidth = 5.dp,
                    color = if (health != null && health < HEALTHY) Care else Leaf,
                    trackColor = LeafWash,
                )
                Column {
                    // A dash until the plant has had a health check.
                    Text(health?.let { "$it%" } ?: "–", style = MaterialTheme.typography.titleMedium, color = Forest)
                    Text(
                        healthLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    SoftCard(
        modifier.height(96.dp).semantics(mergeDescendants = true) {},
        shape = Shapes.Tile,
        contentPadding = 12.dp,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkSoft)
        Text(value, style = MaterialTheme.typography.titleSmall, color = Forest, modifier = Modifier.weight(1f))
    }
}

private const val HEALTHY = 80
