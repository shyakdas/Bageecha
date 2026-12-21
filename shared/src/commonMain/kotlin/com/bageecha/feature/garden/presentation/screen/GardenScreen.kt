@file:Suppress("MagicNumber")

package com.bageecha.feature.garden.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.presentation.BedFilter
import com.bageecha.feature.garden.presentation.GardenUiState
import com.bageecha.feature.garden.presentation.components.BedCard
import com.bageecha.feature.garden.presentation.components.GardenStatsRow
import com.bageecha.resources.Res
import com.bageecha.resources.garden_add_plant
import com.bageecha.resources.garden_empty
import com.bageecha.resources.garden_filter_all
import com.bageecha.resources.garden_filter_care
import com.bageecha.resources.garden_search
import com.bageecha.resources.garden_title
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SegmentedTabs
import com.bageecha.ui.motion.riseIn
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
    onOpenPlant: (String) -> Unit,
    onAddPlant: () -> Unit,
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
        gardenHeader(state, onQueryChanged, onFilterSelected, onAddPlant)
        items(state.beds, key = { it.id }) { bed ->
            BedCard(bed, onClick = { onOpenPlant(bed.featuredPlantId) }, modifier = Modifier.animateItem())
        }
        if (state.isEmpty) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    stringResource(Res.string.garden_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.Gap24),
                )
            }
        }
    }
}

private fun LazyGridScope.gardenHeader(
    state: GardenUiState,
    onQueryChanged: (String) -> Unit,
    onFilterSelected: (BedFilter) -> Unit,
    onAddPlant: () -> Unit,
) {
    item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
        Row(Modifier.fillMaxWidth().riseIn(0), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.garden_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Forest,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(onClick = onAddPlant, modifier = Modifier.padding(start = Dimens.Gap8)) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(stringResource(Res.string.garden_add_plant))
            }
        }
    }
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
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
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
}
