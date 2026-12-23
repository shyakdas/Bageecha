@file:Suppress("MagicNumber")

package com.bageecha.feature.plant.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.NamingState
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.plant.presentation.HealthCheckRun
import com.bageecha.feature.plant.presentation.PlantDetailUiState
import com.bageecha.resources.Res
import com.bageecha.resources.a11y_health_check
import com.bageecha.resources.a11y_health_not_checked
import com.bageecha.resources.health_check_again
import com.bageecha.resources.health_check_now
import com.bageecha.resources.health_checking
import com.bageecha.resources.plant_health
import com.bageecha.resources.plant_health_issue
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

/**
 * Water, sun and health at a glance. The tiles grow with long labels and large text, so nothing is cut
 * or broken mid-word. Before the plant has had a health check, Health says why: the AI is still looking
 * at the Add plant photo, a check is running, or it can be checked now with a tap ([onCheckHealth]).
 */
@Composable
fun PlantStats(
    plant: Plant,
    modifier: Modifier = Modifier,
    healthCheck: HealthCheckRun = HealthCheckRun.Idle,
    onCheckHealth: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10),
    ) {
        val water = if (plant.waterEveryDays == 1) {
            stringResource(Res.string.plant_water_daily)
        } else {
            stringResource(Res.string.plant_water_every, plant.waterEveryDays)
        }
        val tile = Modifier.weight(1f).fillMaxHeight().heightIn(min = TILE_HEIGHT)
        StatCard(stringResource(Res.string.plant_water), water, tile)
        StatCard(stringResource(Res.string.plant_sun), stringResource(plant.sunlight.label), tile)
        HealthCard(plant, healthCheck, onCheckHealth, tile)
    }
}

/**
 * Water, sun and health, then what the last health check found wrong, if anything. A tap on Health
 * runs [onCheckHealth] where the page [PlantDetailUiState.canCheckHealth].
 */
@Composable
fun PlantStatsWithIssue(
    plant: Plant,
    state: PlantDetailUiState,
    onCheckHealth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        PlantStats(
            plant = plant,
            healthCheck = state.healthCheck,
            onCheckHealth = onCheckHealth.takeIf { state.canCheckHealth },
        )
        val issue = plant.issue?.takeIf { plant.healthPercent != null }
        if (issue != null) {
            Text(
                stringResource(Res.string.plant_health_issue, issue),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft,
            )
        }
    }
}

/** What the Health tile says, and whether a tap starts a check. */
private class HealthTile(val status: String, val waiting: Boolean, val canTap: Boolean)

@Composable
private fun healthTile(plant: Plant, healthCheck: HealthCheckRun, canCheck: Boolean): HealthTile {
    val health = plant.healthPercent
    val looking = plant.namingState == NamingState.Pending || healthCheck == HealthCheckRun.Checking
    val waiting = health == null && looking
    val canTap = health == null && !waiting && canCheck
    val status = when {
        health != null -> "$health%"
        waiting -> stringResource(Res.string.health_checking)
        healthCheck == HealthCheckRun.Failed && canTap -> stringResource(Res.string.health_check_again)
        canTap -> stringResource(Res.string.health_check_now)
        else -> stringResource(Res.string.a11y_health_not_checked)
    }
    return HealthTile(status, waiting, canTap)
}

@Composable
private fun HealthCard(
    plant: Plant,
    healthCheck: HealthCheckRun,
    onCheckHealth: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(Res.string.plant_health)
    val tile = healthTile(plant, healthCheck, canCheck = onCheckHealth != null)
    val tapLabel = stringResource(Res.string.a11y_health_check)
    val tap = if (tile.canTap && onCheckHealth != null) {
        Modifier.clickable(onClickLabel = tapLabel, role = Role.Button, onClick = onCheckHealth)
    } else {
        Modifier
    }
    SoftCard(
        modifier
            .then(tap)
            // One stop for TalkBack: "Health, 82%", or "Health, Check now" with the tap action.
            .clearAndSetSemantics {
                contentDescription = "$label, ${tile.status}"
                if (tile.waiting) liveRegion = LiveRegionMode.Polite
            },
        shape = Shapes.Tile,
        contentPadding = 12.dp,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkSoft)
        val health = plant.healthPercent
        if (health != null) {
            HealthScore(health, tile.status)
        } else {
            Text(
                tile.status,
                style = MaterialTheme.typography.titleSmall,
                color = if (tile.canTap) Leaf else Forest,
                textDecoration = if (tile.canTap) TextDecoration.Underline else null,
            )
        }
    }
}

/** The last check's score as a small ring with the number beside it. */
@Composable
private fun HealthScore(health: Int, text: String) {
    Row(
        modifier = Modifier.padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ProgressRing(
            progress = health / 100f,
            size = 28.dp,
            strokeWidth = 4.dp,
            color = if (health < HEALTHY) Care else Leaf,
            trackColor = LeafWash,
        )
        Text(text, style = MaterialTheme.typography.titleSmall, color = Forest)
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    SoftCard(
        modifier.semantics(mergeDescendants = true) {},
        shape = Shapes.Tile,
        contentPadding = 12.dp,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkSoft)
        Text(value, style = MaterialTheme.typography.titleSmall, color = Forest)
    }
}

private const val HEALTHY = 80
private val TILE_HEIGHT = 96.dp
