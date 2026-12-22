@file:Suppress("MagicNumber")

package com.bageecha.feature.bed.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyListScope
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
import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.feature.garden.domain.model.NamingState
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.resources.Res
import com.bageecha.resources.a11y_open_plant
import com.bageecha.resources.bed_empty_body
import com.bageecha.resources.bed_empty_title
import com.bageecha.resources.bed_missing_body
import com.bageecha.resources.bed_missing_title
import com.bageecha.resources.bed_summary
import com.bageecha.resources.garden_add_plant
import com.bageecha.resources.garden_go_to
import com.bageecha.resources.plant_naming
import com.bageecha.resources.plant_tap_to_name
import com.bageecha.resources.plant_water_daily
import com.bageecha.resources.plant_water_every
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.LoadFailedPanel
import com.bageecha.ui.components.NamingBanner
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.PlantPicture
import com.bageecha.ui.components.Skeleton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.StateIcon
import com.bageecha.ui.components.StatePanel
import com.bageecha.ui.theme.AiInk
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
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
        item(key = "top") { BedTopBar(bed?.bed, onBack) }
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

            else -> plantList(bed.plants, onOpenPlant)
        }
        if (bed != null && !state.isLoading && !state.loadFailed) {
            item(key = "edit") { BedEditButtons(actions, Modifier.padding(top = Dimens.Gap8)) }
        }
    }
    bed?.let { BedDialogs(state, it.bed.name, it.plants.size, actions) }
}

/** The bed's plants, under a note while the AI is naming some of them (or couldn't). */
private fun LazyListScope.plantList(
    plants: List<Plant>,
    onOpenPlant: (String) -> Unit,
) {
    val waiting = plants.count { it.namingState == NamingState.Pending }
    val failed = plants.count { it.namingState == NamingState.Failed }
    if (waiting > 0 || failed > 0) item(key = "naming") { NamingBanner(waiting, failed) }
    items(plants, key = { it.id }) { plant ->
        PlantRow(plant, onClick = { onOpenPlant(plant.id) }, modifier = Modifier.animateItem())
    }
}

/** The back button, the bed's name as the screen's heading, and how many plants need care. */
@Composable
private fun BedTopBar(
    bed: Bed?,
    onBack: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
    ) {
        BackButton(onClick = onBack)
        Column {
            Text(
                bed?.name.orEmpty(),
                style = MaterialTheme.typography.headlineMedium,
                color = Forest,
                modifier = Modifier.asHeading(),
            )
            bed?.let {
                Text(
                    stringResource(Res.string.bed_summary, it.plantCount, it.needCare),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft,
                )
            }
        }
    }
}

@Composable
private fun PlantRow(
    plant: Plant,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SoftCard(
        modifier.fillMaxWidth().clickable(
            role = Role.Button,
            onClickLabel = stringResource(Res.string.a11y_open_plant),
            onClick = onClick,
        ),
        contentPadding = 12.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
        ) {
            PlantPicture(plant.kind, plant.id, artSize = 56.dp, modifier = Modifier.size(64.dp))
            Column(Modifier.weight(1f)) {
                val pending = plant.namingState == NamingState.Pending
                val failed = plant.namingState == NamingState.Failed
                // While the AI names it, the placeholder name isn't final: say so, and keep that name small.
                Text(
                    if (pending) stringResource(Res.string.plant_naming) else plant.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (pending) AiInk else Ink,
                )
                Text(
                    when (plant.namingState) {
                        NamingState.Pending -> plant.name
                        NamingState.Failed -> stringResource(Res.string.plant_tap_to_name)
                        NamingState.None -> waterText(plant)
                    },
                    style = if (failed) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                    color = if (failed) Leaf else InkSoft,
                )
            }
        }
    }
}

@Composable
private fun waterText(plant: Plant): String = if (plant.waterEveryDays == 1) {
    stringResource(Res.string.plant_water_daily)
} else {
    stringResource(Res.string.plant_water_every, plant.waterEveryDays)
}
