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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bageecha.core.format.DateFormats
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.tips.domain.TipId
import com.bageecha.feature.tips.presentation.coachTarget
import com.bageecha.feature.today.presentation.ActionTab
import com.bageecha.feature.today.presentation.Greeting
import com.bageecha.feature.today.presentation.TodayUiState
import com.bageecha.feature.today.presentation.components.CareTaskCard
import com.bageecha.feature.today.presentation.components.ScanFab
import com.bageecha.feature.today.presentation.components.TodayHero
import com.bageecha.resources.Res
import com.bageecha.resources.state_offline
import com.bageecha.resources.today_first_body
import com.bageecha.resources.today_first_button
import com.bageecha.resources.today_first_title
import com.bageecha.resources.today_greeting_afternoon
import com.bageecha.resources.today_greeting_evening
import com.bageecha.resources.today_greeting_morning
import com.bageecha.resources.today_none_body
import com.bageecha.resources.today_none_check
import com.bageecha.resources.today_none_feed
import com.bageecha.resources.today_none_other_check
import com.bageecha.resources.today_none_other_feed
import com.bageecha.resources.today_none_other_water
import com.bageecha.resources.today_none_water
import com.bageecha.resources.today_profile
import com.bageecha.resources.today_tab_check
import com.bageecha.resources.today_tab_feed
import com.bageecha.resources.today_tab_water
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.BannerTone
import com.bageecha.ui.components.LoadFailedPanel
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SegmentedTabs
import com.bageecha.ui.components.Skeleton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.StatusBanner
import com.bageecha.ui.locale.LocalDateNames
import com.bageecha.ui.motion.bob
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.OnLime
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
    onAddPlant: () -> Unit = {},
    onRetry: () -> Unit = {},
    onSignOut: () -> Unit = {},
    weather: @Composable (Modifier) -> Unit = {},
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
            item(key = "header") { HeaderAndWeather(state, onOpenSettings, weather) }
            if (state.isOffline) {
                item(key = "offline") {
                    StatusBanner(stringResource(Res.string.state_offline), BannerTone.Offline, Modifier.animateItem())
                }
            }
            when {
                state.loadFailed -> item(key = "failed") {
                    LoadFailedPanel(onRetry, onSignOut, Modifier.padding(top = Dimens.Gap24))
                }

                state.isLoading -> item(key = "loading") { TodaySkeleton() }

                !state.hasPlants -> {
                    item(key = "hero") { TodayHero(state, Modifier.riseIn(1)) }
                    item(key = "first") { FirstPlantCard(onAddPlant, Modifier.riseIn(2)) }
                }

                else -> {
                    item(key = "hero") { TodayHero(state, Modifier.riseIn(1).coachTarget(TipId.TodayList)) }
                    item(key = "tabs") {
                        SegmentedTabs(
                            labels = state.tabs.map { tabLabel(it) },
                            selectedIndex = CareAction.entries.indexOf(state.selectedAction),
                            onSelect = { onActionSelected(CareAction.entries[it]) },
                            modifier = Modifier.riseIn(2),
                        )
                    }
                    taskCards(state, onToggleDone, onOpenPlant)
                    if (state.tasks.isEmpty()) item(key = "tab-empty") { EmptyTab(state) }
                }
            }
        }
        ScanFab(
            onClick = onScan,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = Dimens.BottomBarClearance - 8.dp)
                .coachTarget(TipId.HealthCheck, onScan),
        )
    }
}

/** Today's jobs for the picked tab. The first open watering job is where the first-run tip points. */
private fun LazyListScope.taskCards(
    state: TodayUiState,
    onToggleDone: (CareTask) -> Unit,
    onOpenPlant: (String) -> Unit,
) {
    val tipTaskId = state.tasks.firstOrNull { it.action == CareAction.Water && !it.isDone }?.id
    items(state.tasks, key = { it.id }) { task ->
        val tipTarget = if (task.id == tipTaskId) {
            Modifier.coachTarget(TipId.MarkWatered) { onToggleDone(task) }
        } else {
            Modifier
        }
        CareTaskCard(
            task = task,
            onToggleDone = { onToggleDone(task) },
            onOpenPlant = { onOpenPlant(task.plantId) },
            showDrops = task.id == state.justCompletedTaskId,
            modifier = Modifier.animateItem().then(tipTarget),
        )
    }
}

/** The date and greeting, with the weather line for the owner's town under them. */
@Composable
private fun HeaderAndWeather(
    state: TodayUiState,
    onOpenSettings: () -> Unit,
    weather: @Composable (Modifier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap14)) {
        TodayHeader(state, onOpenSettings, Modifier.riseIn(0))
        weather(Modifier.riseIn(1))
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
                Text(
                    DateFormats.dayAndDate(it.date, LocalDateNames.current),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft,
                )
            }
            val greeting = when (state.greeting) {
                Greeting.Morning -> Res.string.today_greeting_morning
                Greeting.Afternoon -> Res.string.today_greeting_afternoon
                Greeting.Evening -> Res.string.today_greeting_evening
            }
            Text(
                stringResource(greeting),
                style = MaterialTheme.typography.headlineMedium,
                color = Forest,
                modifier = Modifier.asHeading(),
            )
        }
        val profileLabel = stringResource(Res.string.today_profile)
        Surface(
            onClick = onOpenSettings,
            shape = CircleShape,
            color = Lime,
            modifier = Modifier.size(46.dp).semantics { contentDescription = profileLabel },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = state.ownerInitial, style = MaterialTheme.typography.titleMedium, color = OnLime)
            }
        }
    }
}

@Composable
private fun tabLabel(tab: ActionTab): String = when (tab.action) {
    CareAction.Water -> stringResource(Res.string.today_tab_water, tab.openCount)
    CareAction.Check -> stringResource(Res.string.today_tab_check, tab.openCount)
    CareAction.Feed -> stringResource(Res.string.today_tab_feed, tab.openCount)
}

/** Placeholders shaped like the hero, the tabs and two task cards. */
@Composable
private fun TodaySkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap14)) {
        Row(
            Modifier.fillMaxWidth().background(ForestFill, Shapes.Card).padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Skeleton(Modifier.size(96.dp), shape = CircleShape, onDark = true)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
                Skeleton(Modifier.fillMaxWidth(0.8f).height(18.dp), onDark = true)
                Skeleton(Modifier.fillMaxWidth().height(12.dp), onDark = true)
                Skeleton(Modifier.fillMaxWidth(0.6f).height(12.dp), onDark = true)
            }
        }
        Skeleton(Modifier.fillMaxWidth().height(48.dp), shape = Shapes.Tile)
        repeat(2) { TaskCardSkeleton() }
    }
}

@Composable
private fun TaskCardSkeleton() {
    SoftCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Skeleton(Modifier.size(72.dp), shape = Shapes.Tile)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
                Skeleton(Modifier.fillMaxWidth(0.6f).height(16.dp))
                Skeleton(Modifier.fillMaxWidth(0.85f).height(12.dp))
            }
        }
        Skeleton(Modifier.padding(top = Dimens.Gap12).fillMaxWidth().height(48.dp), shape = Shapes.Tile)
    }
}

/** A new garden: one clear next step instead of an empty list. */
@Composable
private fun FirstPlantCard(
    onAddPlant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier.fillMaxWidth(), contentPadding = 22.dp) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
        ) {
            Box(Modifier.size(120.dp).bob().background(LeafWash, Shapes.Card), contentAlignment = Alignment.Center) {
                PlantArt(PlantKind.Money, size = 100.dp, swaying = true)
            }
            Text(
                stringResource(Res.string.today_first_title),
                style = MaterialTheme.typography.titleLarge,
                color = Forest,
                textAlign = TextAlign.Center,
                modifier = Modifier.asHeading(),
            )
            Text(
                stringResource(Res.string.today_first_body),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft,
                textAlign = TextAlign.Center,
            )
            PrimaryButton(
                onClick = onAddPlant,
                modifier = Modifier.fillMaxWidth().coachTarget(TipId.AddPlant, onAddPlant),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(stringResource(Res.string.today_first_button))
            }
        }
    }
}

/** This tab has nothing today; point to the tab that still has work, if any. */
@Composable
private fun EmptyTab(state: TodayUiState) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = Dimens.Gap24, horizontal = Dimens.Gap12),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap10),
    ) {
        Box(Modifier.size(72.dp).background(LeafWash, Shapes.Tile), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Leaf, modifier = Modifier.size(36.dp))
        }
        val title = when (state.selectedAction) {
            CareAction.Water -> Res.string.today_none_water
            CareAction.Check -> Res.string.today_none_check
            CareAction.Feed -> Res.string.today_none_feed
        }
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            color = Forest,
            modifier = Modifier.asHeading(),
        )
        val other = state.busiestOtherTab
        val body = when (other?.action) {
            null -> stringResource(Res.string.today_none_body)
            CareAction.Water -> stringResource(Res.string.today_none_other_water, other.openCount)
            CareAction.Check -> stringResource(Res.string.today_none_other_check, other.openCount)
            CareAction.Feed -> stringResource(Res.string.today_none_other_feed, other.openCount)
        }
        Text(body, style = MaterialTheme.typography.bodyMedium, color = InkSoft, textAlign = TextAlign.Center)
    }
}
