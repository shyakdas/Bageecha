@file:Suppress("MagicNumber")

package com.bageecha.feature.addplant.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.bageecha.feature.addplant.presentation.AddPlantUiState
import com.bageecha.feature.addplant.presentation.AddPlantViewModel
import com.bageecha.feature.addplant.presentation.NameGuess
import com.bageecha.feature.addplant.presentation.components.ConfettiBurst
import com.bageecha.feature.addplant.presentation.components.PhotoSlot
import com.bageecha.feature.plant.presentation.components.label
import com.bageecha.resources.Res
import com.bageecha.resources.add_bed
import com.bageecha.resources.add_days
import com.bageecha.resources.add_every_day
import com.bageecha.resources.add_fewer_days
import com.bageecha.resources.add_looks_like
import com.bageecha.resources.add_more_days
import com.bageecha.resources.add_name
import com.bageecha.resources.add_name_hint
import com.bageecha.resources.add_name_used
import com.bageecha.resources.add_save
import com.bageecha.resources.add_saved
import com.bageecha.resources.add_sunlight
import com.bageecha.resources.add_title
import com.bageecha.resources.add_use_name
import com.bageecha.resources.add_water_every
import com.bageecha.resources.ai_guess_on_phone
import com.bageecha.ui.components.AiBadge
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.ChoiceChip
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.Outline
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** Add a plant: photo first (the AI suggests a name), then bed, sunlight and watering. */
@Composable
fun AddPlantScreen(
    state: AddPlantUiState,
    actions: AddPlantActions,
) {
    Box(Modifier.fillMaxSize().background(Paper)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
            ) {
                BackButton(onClick = actions.onBack)
                Text(
                    stringResource(Res.string.add_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Forest,
                )
            }
            PhotoSlot(state.photo, state.guess?.kind, actions.onTakePhoto, Modifier.riseIn(0))
            AnimatedVisibility(visible = state.guess != null, enter = fadeIn() + slideInVertically { -it / 2 }) {
                state.guess?.let { GuessCard(it, state.guessUsed, actions.onUseGuess) }
            }
            NameField(state.name, actions.onNameChanged, Modifier.riseIn(1))
            ChipRow(stringResource(Res.string.add_bed), AddPlantViewModel.BedOptions, state.bedName, {
                it
            }, actions.onBedPicked)
            ChipRow(
                stringResource(Res.string.add_sunlight),
                AddPlantViewModel.SunlightOptions,
                state.sunlight,
                { stringResource(it.label) },
                actions.onSunlightPicked,
            )
            WaterStepper(state.waterEveryDays, actions.onFewerDays, actions.onMoreDays)
            SaveArea(state, actions, Modifier.padding(top = Dimens.Gap8))
        }
    }
}

@Composable
private fun GuessCard(
    guess: NameGuess,
    used: Boolean,
    onUse: () -> Unit,
) {
    SoftCard(Modifier.fillMaxWidth(), shape = Shapes.Tile, contentPadding = 14.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AiBadge(stringResource(Res.string.ai_guess_on_phone))
                Text(
                    stringResource(Res.string.add_looks_like, guess.name, guess.confidencePercent),
                    style = MaterialTheme.typography.titleSmall,
                    color = Forest,
                )
            }
            ChoiceChip(
                text = stringResource(if (used) Res.string.add_name_used else Res.string.add_use_name),
                selected = used,
                onClick = onUse,
            )
        }
    }
}

@Composable
private fun NameField(
    name: String,
    onNameChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(stringResource(Res.string.add_name), style = MaterialTheme.typography.labelMedium, color = InkSoft)
        OutlinedTextField(
            value = name,
            onValueChange = onNameChanged,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.add_name_hint), color = InkMuted) },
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipRow(
    label: String,
    options: List<T>,
    selected: T,
    text: @Composable (T) -> String,
    onPick: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkSoft)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap8),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap8),
        ) {
            options.forEach { option -> ChoiceChip(text(option), option == selected, { onPick(option) }) }
        }
    }
}

@Composable
private fun WaterStepper(
    days: Int,
    onFewer: () -> Unit,
    onMore: () -> Unit,
) {
    SoftCard(Modifier.fillMaxWidth(), shape = Shapes.Tile, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.add_water_every),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft,
                )
                val value = if (days ==
                    1
                ) {
                    stringResource(Res.string.add_every_day)
                } else {
                    stringResource(Res.string.add_days, days)
                }
                Text(value, style = MaterialTheme.typography.titleLarge, color = Forest)
            }
            StepButton(
                Icons.Rounded.Remove,
                stringResource(Res.string.add_fewer_days),
                days > AddPlantViewModel.MIN_DAYS,
                onFewer,
            )
            StepButton(
                Icons.Rounded.Add,
                stringResource(Res.string.add_more_days),
                days < AddPlantViewModel.MAX_DAYS,
                onMore,
            )
        }
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.padding(start = Dimens.Gap8).size(Dimens.MinTouch),
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = LeafWash, contentColor = Forest),
    ) {
        Icon(icon, contentDescription = label)
    }
}

@Composable
private fun SaveArea(
    state: AddPlantUiState,
    actions: AddPlantActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().height(Dimens.ButtonHeight + 40.dp), contentAlignment = Alignment.BottomCenter) {
        val saved = state.savedName
        if (saved == null) {
            PrimaryButton(onClick = actions.onSave, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.add_save))
            }
        } else {
            ConfettiBurst(Modifier.fillMaxWidth().height(260.dp))
            PrimaryButton(
                onClick = actions.onSeeGarden,
                containerColor = Lime,
                contentColor = Forest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Text(stringResource(Res.string.add_saved, saved))
            }
        }
    }
}
