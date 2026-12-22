@file:Suppress("MagicNumber")

package com.bageecha.feature.garden.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.presentation.BedFilter
import com.bageecha.feature.garden.presentation.GardenUiState
import com.bageecha.feature.garden.presentation.components.BedCard
import com.bageecha.feature.garden.presentation.components.GardenStatsRow
import com.bageecha.feature.tips.domain.TipId
import com.bageecha.feature.tips.presentation.coachTarget
import com.bageecha.resources.Res
import com.bageecha.resources.garden_add_plant
import com.bageecha.resources.garden_beds_hint
import com.bageecha.resources.garden_clear_search
import com.bageecha.resources.garden_empty_body
import com.bageecha.resources.garden_empty_title
import com.bageecha.resources.garden_filter_all
import com.bageecha.resources.garden_filter_care
import com.bageecha.resources.garden_no_match_body
import com.bageecha.resources.garden_no_match_title
import com.bageecha.resources.garden_none_need_care
import com.bageecha.resources.garden_search
import com.bageecha.resources.garden_title
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.LoadFailedPanel
import com.bageecha.ui.components.NamingBanner
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SegmentedTabs
import com.bageecha.ui.components.Skeleton
import com.bageecha.ui.components.StateIcon
import com.bageecha.ui.components.StatePanel
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Outline
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** All beds at a glance, with search and a "needs care" filter. */
@Composable
fun GardenScreen(
    state: GardenUiState,
    onQueryChanged: (String) -> Unit,
    onFilterSelected: (BedFilter) -> Unit,
    onOpenBed: (String) -> Unit,
    onAddPlant: () -> Unit,
    onRetry: () -> Unit = {},
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().background(Paper).statusBarsPadding(),
        contentPadding = PaddingValues(
            start = Dimens.ScreenPadding,
            end = Dimens.ScreenPadding,
            top = Dimens.Gap12,
            bottom = Dimens.BottomBarClearance + Dimens.Gap16,
        ),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        when {
            state.loadFailed -> {
                titleRow(onAddPlant)
                fullWidth("failed") { LoadFailedPanel(onRetry, null, Modifier.padding(top = Dimens.Gap24)) }
            }

            state.isLoading -> gardenSkeleton(onAddPlant)

            state.isGardenEmpty -> {
                titleRow(onAddPlant)
                fullWidth("empty") {
                    StatePanel(
                        title = stringResource(Res.string.garden_empty_title),
                        body = stringResource(Res.string.garden_empty_body),
                        modifier = Modifier.padding(top = Dimens.Gap32),
                        primaryLabel = stringResource(Res.string.garden_add_plant),
                        onPrimary = onAddPlant,
                        primaryIcon = Icons.Rounded.Add,
                    ) { PlantArt(PlantKind.Money, size = 112.dp, swaying = true) }
                }
            }

            else -> {
                gardenHeader(state, onQueryChanged, onFilterSelected, onAddPlant)
                items(state.beds, key = { it.id }) { bed ->
                    BedCard(bed, onClick = { onOpenBed(bed.id) }, modifier = Modifier.animateItem())
                }
                if (state.noMatches) {
                    fullWidth("no-matches") { NoMatches(state.query, onQueryChanged, onFilterSelected) }
                }
            }
        }
    }
}

/** Placeholders in the shape of the stats, search and bed cards while the garden loads. */
private fun LazyGridScope.gardenSkeleton(onAddPlant: () -> Unit) {
    titleRow(onAddPlant)
    fullWidth("stats-loading") {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
            repeat(3) { Skeleton(Modifier.weight(1f).height(72.dp), shape = Shapes.Tile) }
        }
    }
    fullWidth("search-loading") { Skeleton(Modifier.fillMaxWidth().height(56.dp), shape = Shapes.Tile) }
    items(4, key = { "bed-loading-$it" }) { Skeleton(Modifier.fillMaxWidth().height(196.dp), Shapes.Card) }
}

/** Nothing matches the search words or the filter; keeps the words so a typo is easy to fix. */
@Composable
private fun NoMatches(
    query: String,
    onQueryChanged: (String) -> Unit,
    onFilterSelected: (BedFilter) -> Unit,
) {
    StatePanel(
        title = if (query.isBlank()) {
            stringResource(Res.string.garden_none_need_care)
        } else {
            stringResource(Res.string.garden_no_match_title, query.trim())
        },
        body = stringResource(Res.string.garden_no_match_body),
        modifier = Modifier.padding(top = Dimens.Gap16),
        secondaryLabel = stringResource(Res.string.garden_clear_search),
        onSecondary = {
            onQueryChanged("")
            onFilterSelected(BedFilter.All)
        },
    ) { StateIcon(Icons.Rounded.SearchOff) }
}

private fun LazyGridScope.fullWidth(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

private fun LazyGridScope.gardenHeader(
    state: GardenUiState,
    onQueryChanged: (String) -> Unit,
    onFilterSelected: (BedFilter) -> Unit,
    onAddPlant: () -> Unit,
) {
    titleRow(onAddPlant)
    if (state.naming.waiting > 0 || state.naming.failed > 0) {
        fullWidth("naming") { NamingBanner(state.naming.waiting, state.naming.failed) }
    }
    gardenControls(state, onQueryChanged, onFilterSelected)
}

private fun LazyGridScope.titleRow(onAddPlant: () -> Unit) {
    item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
        Row(Modifier.fillMaxWidth().riseIn(0), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.garden_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Forest,
                modifier = Modifier.asHeading().weight(1f),
            )
            PrimaryButton(
                onClick = onAddPlant,
                modifier = Modifier.padding(start = Dimens.Gap8).coachTarget(TipId.AddPlant, onAddPlant),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(stringResource(Res.string.garden_add_plant))
            }
        }
    }
}

private fun LazyGridScope.gardenControls(
    state: GardenUiState,
    onQueryChanged: (String) -> Unit,
    onFilterSelected: (BedFilter) -> Unit,
) {
    item(key = "stats", span = { GridItemSpan(maxLineSpan) }) { GardenStatsRow(state.stats, Modifier.riseIn(1)) }
    item(key = "search", span = { GridItemSpan(maxLineSpan) }) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChanged,
            modifier = Modifier.fillMaxWidth().riseIn(2),
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.garden_search), color = InkMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = InkSoft) },
            shape = Shapes.Tile,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Card,
                unfocusedContainerColor = Card,
                focusedBorderColor = Leaf,
                unfocusedBorderColor = Outline,
                cursorColor = Leaf,
            ),
        )
    }
    item(key = "filter", span = { GridItemSpan(maxLineSpan) }) {
        SegmentedTabs(
            labels = listOf(
                stringResource(Res.string.garden_filter_all),
                stringResource(Res.string.garden_filter_care),
            ),
            selectedIndex = BedFilter.entries.indexOf(state.filter),
            onSelect = { onFilterSelected(BedFilter.entries[it]) },
            height = 44.dp,
            modifier = Modifier.riseIn(3),
        )
    }
    item(key = "beds-hint", span = { GridItemSpan(maxLineSpan) }) {
        Text(
            stringResource(Res.string.garden_beds_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSoft,
            modifier = Modifier.riseIn(3),
        )
    }
}
