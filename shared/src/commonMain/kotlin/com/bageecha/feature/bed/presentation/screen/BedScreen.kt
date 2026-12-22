@file:Suppress("MagicNumber")

package com.bageecha.feature.bed.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bageecha.feature.bed.presentation.BedUiState
import com.bageecha.feature.bed.presentation.components.BedDialogs
import com.bageecha.feature.bed.presentation.components.BedEditButtons
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.resources.Res
import com.bageecha.resources.bed_empty_body
import com.bageecha.resources.bed_empty_title
import com.bageecha.resources.bed_missing_body
import com.bageecha.resources.bed_missing_title
import com.bageecha.resources.bed_summary
import com.bageecha.resources.garden_add_plant
import com.bageecha.resources.garden_go_to
import com.bageecha.resources.plant_water_daily
import com.bageecha.resources.plant_water_every
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.LoadFailedPanel
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.Skeleton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.StateIcon
import com.bageecha.ui.components.StatePanel
import com.bageecha.ui.components.tone
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** A bed and its plants, so every plant in a big garden is one tap from My garden. */
@Composable
fun BedScreen(
    state: BedUiState,
    onBack: () -> Unit,
    onOpenPlant: (String) -> Unit,
    onAddPlant: () -> Unit,
    onRetry: () -> Unit,
    actions: BedActions = BedActions(),
) {
    val bed = state.bed
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Paper).statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        item(key = "top") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
            ) {
                BackButton(onClick = onBack)
                Column {
                    Text(bed?.bed?.name.orEmpty(), style = MaterialTheme.typography.headlineMedium, color = Forest)
                    bed?.let {
                        Text(
                            stringResource(Res.string.bed_summary, it.bed.plantCount, it.bed.needCare),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSoft,
                        )
                    }
                }
            }
        }
        when {
            state.loadFailed -> item(key = "failed") { LoadFailedPanel(onRetry, null, Modifier.padding(top = 40.dp)) }

            state.isLoading -> items(4, key = { "loading-$it" }) {
                Skeleton(Modifier.fillMaxWidth().height(88.dp), shape = Shapes.Card)
            }

            state.isMissing || bed == null -> item(key = "missing") {
                StatePanel(
                    title = stringResource(Res.string.bed_missing_title),
                    body = stringResource(Res.string.bed_missing_body),
                    modifier = Modifier.padding(top = 40.dp),
                    primaryLabel = stringResource(Res.string.garden_go_to),
                    onPrimary = onBack,
                ) { StateIcon(Icons.Rounded.SearchOff) }
            }

            bed.plants.isEmpty() -> item(key = "empty") {
                StatePanel(
                    title = stringResource(Res.string.bed_empty_title),
                    body = stringResource(Res.string.bed_empty_body),
                    modifier = Modifier.padding(top = 40.dp),
                    primaryLabel = stringResource(Res.string.garden_add_plant),
                    onPrimary = onAddPlant,
                    primaryIcon = Icons.Rounded.Add,
                ) { PlantArt(bed.bed.kind, size = 112.dp, swaying = true) }
            }

            else -> items(bed.plants, key = { it.id }) { plant ->
                PlantRow(plant, onClick = { onOpenPlant(plant.id) }, modifier = Modifier.animateItem())
            }
        }
        if (bed != null && !state.isLoading && !state.loadFailed) {
            item(key = "edit") { BedEditButtons(actions, Modifier.padding(top = Dimens.Gap8)) }
        }
    }
    bed?.let { BedDialogs(state, it.bed.name, it.plants.size, actions) }
}

@Composable
private fun PlantRow(
    plant: Plant,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick), contentPadding = 12.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
        ) {
            Box(Modifier.size(64.dp).background(plant.kind.tone, Shapes.Tile), contentAlignment = Alignment.Center) {
                PlantArt(plant.kind, size = 56.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(plant.name, style = MaterialTheme.typography.titleMedium, color = Ink)
                val water = if (plant.waterEveryDays == 1) {
                    stringResource(Res.string.plant_water_daily)
                } else {
                    stringResource(Res.string.plant_water_every, plant.waterEveryDays)
                }
                Text(water, style = MaterialTheme.typography.bodySmall, color = InkSoft)
            }
        }
    }
}
