@file:Suppress("MagicNumber")

package com.bageecha.feature.addplant.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.addplant.presentation.AddPlantUiState
import com.bageecha.feature.addplant.presentation.AddPlantViewModel
import com.bageecha.feature.addplant.presentation.components.ConfettiBurst
import com.bageecha.feature.addplant.presentation.components.PhotoCheckCard
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.plant.presentation.components.label
import com.bageecha.resources.Res
import com.bageecha.resources.add_bed
import com.bageecha.resources.add_bed_hint
import com.bageecha.resources.add_days
import com.bageecha.resources.add_every_day
import com.bageecha.resources.add_feed_every
import com.bageecha.resources.add_feed_off
import com.bageecha.resources.add_fewer_days
import com.bageecha.resources.add_more_days
import com.bageecha.resources.add_name
import com.bageecha.resources.add_name_hint
import com.bageecha.resources.add_picture
import com.bageecha.resources.add_save
import com.bageecha.resources.add_save_failed
import com.bageecha.resources.add_saved
import com.bageecha.resources.add_sunlight
import com.bageecha.resources.add_title
import com.bageecha.resources.add_water_every
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.BannerTone
import com.bageecha.ui.components.ChoiceChip
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.StatusBanner
import com.bageecha.ui.components.nameRes
import com.bageecha.ui.components.tone
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Outline
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** Add a plant: a photo the AI names it from, or its picture, name and bed; then sunlight, watering and feeding. */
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
            AddPlantHeader(actions.onBack)
            if (state.canIdentify) {
                PhotoCheckCard(
                    check = state.photo,
                    onPhotoTaken = actions.onPhotoTaken,
                    modifier = Modifier.riseIn(0),
                    canNameLater = state.canNameLater,
                )
            }
            KindPicker(state.kind, actions.onKindPicked, Modifier.riseIn(0))
            TextInput(
                label = stringResource(Res.string.add_name),
                value = state.name,
                hint = stringResource(Res.string.add_name_hint),
                onValueChange = actions.onNameChanged,
                modifier = Modifier.riseIn(1),
            )
            TextInput(
                label = stringResource(Res.string.add_bed),
                value = state.bedName,
                hint = stringResource(Res.string.add_bed_hint),
                onValueChange = actions.onBedChanged,
            )
            if (state.bedNames.isNotEmpty()) {
                ChipRow("", state.bedNames, state.bedName, { it }, actions.onBedChanged)
            }
            ChipRow(
                stringResource(Res.string.add_sunlight),
                AddPlantViewModel.SunlightOptions,
                state.sunlight,
                { stringResource(it.label) },
                actions.onSunlightPicked,
            )
            CareSteppers(state, actions)
            SaveArea(state, actions, Modifier.padding(top = Dimens.Gap8))
        }
    }
}

/** The back button and the screen's title. */
@Composable
private fun AddPlantHeader(onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
    ) {
        BackButton(onClick = onBack)
        Text(
            stringResource(Res.string.add_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Forest,
            modifier = Modifier.asHeading(),
        )
    }
}

/** How often the plant needs water, and food (or none). */
@Composable
private fun CareSteppers(
    state: AddPlantUiState,
    actions: AddPlantActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap16)) {
        Stepper(
            label = stringResource(Res.string.add_water_every),
            value = if (state.waterEveryDays == 1) {
                stringResource(Res.string.add_every_day)
            } else {
                stringResource(Res.string.add_days, state.waterEveryDays)
            },
            canFewer = state.waterEveryDays > AddPlantViewModel.MIN_DAYS,
            canMore = state.waterEveryDays < AddPlantViewModel.MAX_DAYS,
            onFewer = actions.onFewerDays,
            onMore = actions.onMoreDays,
        )
        Stepper(
            label = stringResource(Res.string.add_feed_every),
            value = if (state.feedEveryDays == 0) {
                stringResource(Res.string.add_feed_off)
            } else {
                stringResource(Res.string.add_days, state.feedEveryDays)
            },
            canFewer = state.feedEveryDays > 0,
            canMore = state.feedEveryDays < AddPlantViewModel.MAX_FEED_DAYS,
            onFewer = actions.onFewerFeedDays,
            onMore = actions.onMoreFeedDays,
        )
    }
}

/** The plant drawings to pick from; the picked one shows on Today and in the garden until the plant has a photo. */
@Composable
private fun KindPicker(
    selected: PlantKind,
    onPick: (PlantKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(stringResource(Res.string.add_picture), style = MaterialTheme.typography.labelMedium, color = InkSoft)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10),
        ) {
            PlantKind.entries.forEach { kind ->
                val isSelected = kind == selected
                val label = stringResource(kind.nameRes)
                Box(
                    Modifier
                        .size(76.dp)
                        .background(kind.tone, Shapes.Tile)
                        .border(
                            if (isSelected) 3.dp else 0.dp,
                            if (isSelected) Leaf else Color.Transparent,
                            Shapes.Tile,
                        )
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onPick(kind) })
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    PlantArt(kind, size = 64.dp)
                }
            }
        }
    }
}

@Composable
private fun TextInput(
    label: String,
    value: String,
    hint: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkSoft)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(hint, color = InkMuted) },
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
        if (label.isNotEmpty()) Text(label, style = MaterialTheme.typography.labelMedium, color = InkSoft)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap8),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap8),
        ) {
            options.forEach { option -> ChoiceChip(text(option), option == selected, { onPick(option) }) }
        }
    }
}

@Composable
private fun Stepper(
    label: String,
    value: String,
    canFewer: Boolean,
    canMore: Boolean,
    onFewer: () -> Unit,
    onMore: () -> Unit,
) {
    SoftCard(Modifier.fillMaxWidth(), shape = Shapes.Tile, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = InkSoft)
                Text(value, style = MaterialTheme.typography.titleLarge, color = Forest)
            }
            StepButton(Icons.Rounded.Remove, stringResource(Res.string.add_fewer_days), canFewer, onFewer)
            StepButton(Icons.Rounded.Add, stringResource(Res.string.add_more_days), canMore, onMore)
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
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
                if (state.saveFailed) {
                    StatusBanner(stringResource(Res.string.add_save_failed), BannerTone.Problem)
                }
                PrimaryButton(onClick = actions.onSave, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.add_save))
                }
            }
        } else {
            ConfettiBurst(Modifier.fillMaxWidth().height(260.dp))
            PrimaryButton(
                onClick = actions.onSeeGarden,
                containerColor = Lime,
                contentColor = OnLime,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Text(stringResource(Res.string.add_saved, saved))
            }
        }
    }
}
