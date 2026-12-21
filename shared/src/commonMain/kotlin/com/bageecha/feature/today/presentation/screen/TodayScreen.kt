@file:Suppress("MagicNumber")

package com.bageecha.feature.today.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.core.format.DateFormats
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.today.presentation.ActionTab
import com.bageecha.feature.today.presentation.Greeting
import com.bageecha.feature.today.presentation.TodayUiState
import com.bageecha.feature.today.presentation.components.CareTaskCard
import com.bageecha.feature.today.presentation.components.ScanFab
import com.bageecha.feature.today.presentation.components.TodayHero
import com.bageecha.resources.Res
import com.bageecha.resources.today_greeting_afternoon
import com.bageecha.resources.today_greeting_evening
import com.bageecha.resources.today_greeting_morning
import com.bageecha.resources.today_profile
import com.bageecha.resources.today_tab_check
import com.bageecha.resources.today_tab_feed
import com.bageecha.resources.today_tab_water
import com.bageecha.resources.today_weather
import com.bageecha.ui.components.SegmentedTabs
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** Today: the day's progress and the list of plants to water, check and feed. */
@Composable
fun TodayScreen(
    state: TodayUiState,
    onActionSelected: (CareAction) -> Unit,
    onToggleDone: (CareTask) -> Unit,
    onOpenPlant: (String) -> Unit,
    onScan: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Paper)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = Dimens.Gap12,
                bottom = Dimens.BottomBarClearance + Dimens.Gap32,
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap14),
        ) {
            item(key = "header") { TodayHeader(state, onOpenSettings, Modifier.riseIn(0)) }
            state.weather?.let { tip ->
                item(key = "weather") {
                    WeatherChip(
                        stringResource(Res.string.today_weather, tip.temperatureCelsius, tip.tip),
                        Modifier.riseIn(1),
                    )
                }
            }
            item(key = "hero") { TodayHero(state, Modifier.riseIn(2)) }
            item(key = "tabs") {
                SegmentedTabs(
                    labels = state.tabs.map { tabLabel(it) },
                    selectedIndex = CareAction.entries.indexOf(state.selectedAction),
                    onSelect = { onActionSelected(CareAction.entries[it]) },
                    modifier = Modifier.riseIn(3),
                )
            }
            items(state.tasks, key = { it.id }) { task ->
                CareTaskCard(
                    task = task,
                    onToggleDone = { onToggleDone(task) },
                    onOpenPlant = { onOpenPlant(task.plantId) },
                    onScan = onScan,
                    showDrops = task.id == state.justCompletedTaskId,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        ScanFab(
            onClick = onScan,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = Dimens.BottomBarClearance - 8.dp),
        )
    }
}

@Composable
private fun TodayHeader(
    state: TodayUiState,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            state.now?.let {
                Text(DateFormats.dayAndDate(it.date), style = MaterialTheme.typography.labelMedium, color = InkSoft)
            }
            val greeting = when (state.greeting) {
                Greeting.Morning -> Res.string.today_greeting_morning
                Greeting.Afternoon -> Res.string.today_greeting_afternoon
                Greeting.Evening -> Res.string.today_greeting_evening
            }
            Text(stringResource(greeting), style = MaterialTheme.typography.headlineMedium, color = Forest)
        }
        val profileLabel = stringResource(Res.string.today_profile)
        Surface(
            onClick = onOpenSettings,
            shape = CircleShape,
            color = Lime,
            modifier = Modifier.size(46.dp).semantics { contentDescription = profileLabel },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = state.ownerInitial, style = MaterialTheme.typography.titleMedium, color = Forest)
            }
        }
    }
}

@Composable
private fun WeatherChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().background(
            CareWash,
            Shapes.Tile,
        ).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10),
    ) {
        Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = CareInk, modifier = Modifier.size(Dimens.Icon))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = CareInk)
    }
}

@Composable
private fun tabLabel(tab: ActionTab): String = when (tab.action) {
    CareAction.Water -> stringResource(Res.string.today_tab_water, tab.openCount)
    CareAction.Check -> stringResource(Res.string.today_tab_check, tab.openCount)
    CareAction.Feed -> stringResource(Res.string.today_tab_feed, tab.openCount)
}
