@file:Suppress("MagicNumber")

package com.bageecha.feature.plant.presentation.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.bageecha.core.format.DateFormats
import com.bageecha.core.time.localDate
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.feature.garden.domain.model.NamingState
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.plant.presentation.PlantDetailUiState
import com.bageecha.feature.plant.presentation.components.CareHistory
import com.bageecha.feature.plant.presentation.components.CarePlanCard
import com.bageecha.feature.plant.presentation.components.HistoryRow
import com.bageecha.feature.plant.presentation.components.PlantPhotoActions
import com.bageecha.feature.plant.presentation.components.PlantRenameDialog
import com.bageecha.feature.plant.presentation.components.PlantStatsWithIssue
import com.bageecha.resources.Res
import com.bageecha.resources.garden_go_to
import com.bageecha.resources.history_added
import com.bageecha.resources.history_checked
import com.bageecha.resources.history_fed
import com.bageecha.resources.history_today
import com.bageecha.resources.history_watered
import com.bageecha.resources.history_yesterday
import com.bageecha.resources.plant_delete
import com.bageecha.resources.plant_delete_body
import com.bageecha.resources.plant_delete_confirm
import com.bageecha.resources.plant_delete_keep
import com.bageecha.resources.plant_delete_title
import com.bageecha.resources.plant_history
import com.bageecha.resources.plant_missing_body
import com.bageecha.resources.plant_missing_title
import com.bageecha.resources.plant_naming_failed_note
import com.bageecha.resources.plant_naming_note
import com.bageecha.resources.plant_not_watered
import com.bageecha.resources.plant_photo_of
import com.bageecha.resources.plant_rename
import com.bageecha.resources.plant_sticker
import com.bageecha.resources.plant_subtitle
import com.bageecha.resources.plant_talk
import com.bageecha.resources.plant_watered_days_ago
import com.bageecha.resources.plant_watered_today
import com.bageecha.resources.plant_watered_yesterday
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.LoadFailedPanel
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.components.Skeleton
import com.bageecha.ui.components.StateIcon
import com.bageecha.ui.components.StatePanel
import com.bageecha.ui.components.tone
import com.bageecha.ui.locale.LocalDateNames
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.photo.rememberPhotoBitmap
import com.bageecha.ui.theme.AiInk
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.Danger
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

/** One plant: its photo (or drawing), its care at a glance, what the last check found, and its history. */
@Composable
fun PlantDetailScreen(
    state: PlantDetailUiState,
    onBack: () -> Unit,
    onTalk: () -> Unit,
    onToggleStep: (Int) -> Unit,
    onRetry: () -> Unit = {},
    onAskDelete: () -> Unit = {},
    onCancelDelete: () -> Unit = {},
    onConfirmDelete: () -> Unit = {},
    onTakePhoto: () -> Unit = {},
    onRemovePhoto: () -> Unit = {},
    onAskRename: () -> Unit = {},
    onRenameDraft: (String?) -> Unit = {},
    onSaveRename: () -> Unit = {},
    onCheckHealth: () -> Unit = {},
) {
    val plant = state.plant
    if (plant == null) {
        if (!state.isDeleting) PlantNotShown(state, onBack, onRetry)
        return
    }
    if (state.askDelete) DeletePlantDialog(plant.name, onConfirmDelete, onCancelDelete)
    state.renameDraft?.let { draft -> PlantRenameDialog(draft, onRenameDraft, onSaveRename) { onRenameDraft(null) } }
    Column(Modifier.fillMaxSize().background(Paper).verticalScroll(rememberScrollState())) {
        PlantHero(plant, state.photo, onBack)
        Column(
            modifier = Modifier
                .offset(y = (-28).dp)
                .background(Paper, Shapes.Sheet)
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.Gap24),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        ) {
            Column(Modifier.riseIn(0)) {
                Text(
                    plant.name,
                    style = MaterialTheme.typography.displaySmall,
                    color = Forest,
                    modifier = Modifier.asHeading(),
                )
                Text(
                    stringResource(Res.string.plant_subtitle, plant.bedName, lastWatered(plant)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft,
                )
                NamingNote(plant.namingState)
                PlantActions(state, onAskRename, onTakePhoto, onRemovePhoto)
            }
            PlantStatsWithIssue(plant, state, onCheckHealth, Modifier.riseIn(1))
            plant.diagnosis?.let { diagnosis ->
                CarePlanCard(diagnosis, state.doneSteps, onToggleStep, Modifier.riseIn(2))
            }
            PrimaryButton(onClick = onTalk, modifier = Modifier.fillMaxWidth().riseIn(3)) {
                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
                Text(stringResource(Res.string.plant_talk), maxLines = 1)
            }
            Text(
                stringResource(Res.string.plant_history),
                style = MaterialTheme.typography.titleLarge,
                color = Forest,
                modifier = Modifier.asHeading(),
            )
            CareHistory(historyRows(plant), Modifier.riseIn(4))
            SecondaryButton(
                onClick = onAskDelete,
                contentColor = Danger,
                modifier = Modifier.fillMaxWidth().padding(top = Dimens.Gap8),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
                Text(stringResource(Res.string.plant_delete), maxLines = 1)
            }
        }
    }
}

/** While the AI names a plant added from a photo, or once it couldn't, a line saying so. */
@Composable
private fun NamingNote(naming: NamingState) {
    val note = when (naming) {
        NamingState.Pending -> Res.string.plant_naming_note
        NamingState.Failed -> Res.string.plant_naming_failed_note
        NamingState.None -> return
    }
    Text(
        stringResource(note),
        style = MaterialTheme.typography.bodyLarge,
        color = if (naming == NamingState.Pending) AiInk else CareInk,
        modifier = Modifier.padding(top = Dimens.Gap8),
    )
}

/** Rename, and add, change or remove the photo; they wrap onto a second line when the words are long. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlantActions(
    state: PlantDetailUiState,
    onAskRename: () -> Unit,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        verticalArrangement = Arrangement.Center,
    ) {
        if (state.canRename) {
            TextButton(onClick = onAskRename, contentPadding = PaddingValues(vertical = Dimens.Gap4)) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = Leaf,
                    modifier = Modifier.size(Dimens.IconSmall),
                )
                Text(
                    stringResource(Res.string.plant_rename),
                    color = Leaf,
                    modifier = Modifier.padding(start = Dimens.Gap4),
                )
            }
        }
        PlantPhotoActions(state.photo != null, onTakePhoto, onRemovePhoto)
    }
}

@Composable
private fun PlantHero(
    plant: Plant,
    photo: PlantPhoto?,
    onBack: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(340.dp)
            .background(Brush.verticalGradient(listOf(plant.kind.tone, Paper))),
    ) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(Dimens.Gap16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(onClick = onBack, containerColor = Card.copy(alpha = 0.8f))
            Box(Modifier.weight(1f))
            plant.sticker?.let { sticker ->
                Row(
                    Modifier.background(
                        Color.White.copy(alpha = 0.8f),
                        Shapes.Pill,
                    ).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = OnLime,
                        modifier = Modifier.size(Dimens.IconSmall),
                    )
                    Text(
                        stringResource(Res.string.plant_sticker, sticker),
                        style = MaterialTheme.typography.labelMedium,
                        color = OnLime,
                    )
                }
            }
        }
        HeroPicture(plant, photo)
    }
}

/** The owner's photo of the plant in a frame, or its swaying drawing when there is none. */
@Composable
private fun BoxScope.HeroPicture(plant: Plant, photo: PlantPhoto?) {
    val image = rememberPhotoBitmap(photo)
    if (image != null) {
        Image(
            image,
            contentDescription = stringResource(Res.string.plant_photo_of, plant.name),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 44.dp)
                .riseIn(0, 80f)
                .size(210.dp)
                .clip(Shapes.Card)
                .border(4.dp, Card, Shapes.Card),
        )
    } else {
        PlantArt(
            plant.kind,
            size = 250.dp,
            swaying = true,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp).riseIn(0, 80f),
        )
    }
}

@Composable
private fun historyRows(plant: Plant): List<HistoryRow> = plant.history.map { event ->
    val title = when (event.type) {
        CareEventType.Water -> stringResource(Res.string.history_watered)
        CareEventType.Feed -> stringResource(Res.string.history_fed)
        CareEventType.Check -> event.detail ?: stringResource(Res.string.history_checked)
        CareEventType.Added -> stringResource(Res.string.history_added, event.detail ?: plant.bedName)
        CareEventType.Note -> event.detail.orEmpty()
    }
    HistoryRow(title, whenText(event.at), event.type)
}

/** "Today 7:10 AM", "Yesterday 6:55 PM" or "3 Nov". */
@Composable
private fun whenText(at: Instant): String {
    val zone = TimeZone.currentSystemDefault()
    val local = at.toLocalDateTime(zone)
    val today = Clock.System.now().localDate(zone)
    val names = LocalDateNames.current
    val time = DateFormats.time(local.time, names = names)
    return when (local.date) {
        today -> stringResource(Res.string.history_today, time)
        today.minus(1, DateTimeUnit.DAY) -> stringResource(Res.string.history_yesterday, time)
        else -> DateFormats.dayAndMonth(local.date, names)
    }
}

/** "watered today", "watered 3 days ago" or "not watered yet". */
@Composable
private fun lastWatered(plant: Plant): String {
    val zone = TimeZone.currentSystemDefault()
    val last = plant.lastWateredAt?.localDate(zone) ?: return stringResource(Res.string.plant_not_watered)
    return when (val days = last.daysUntil(Clock.System.now().localDate(zone))) {
        0 -> stringResource(Res.string.plant_watered_today)
        1 -> stringResource(Res.string.plant_watered_yesterday)
        else -> stringResource(Res.string.plant_watered_days_ago, days)
    }
}

/** Loading placeholders, the error panel, or "not in your garden" for an old link. */
@Composable
private fun PlantNotShown(
    state: PlantDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(Paper).statusBarsPadding().padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
    ) {
        BackButton(onClick = onBack)
        when {
            state.loadFailed -> LoadFailedPanel(onRetry, null, Modifier.padding(top = 40.dp))

            state.isMissing -> StatePanel(
                title = stringResource(Res.string.plant_missing_title),
                body = stringResource(Res.string.plant_missing_body),
                modifier = Modifier.padding(top = 40.dp),
                primaryLabel = stringResource(Res.string.garden_go_to),
                onPrimary = onBack,
            ) { StateIcon(Icons.Rounded.SearchOff) }

            else -> {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
                ) {
                    Skeleton(Modifier.size(150.dp), shape = Shapes.Card)
                    Skeleton(Modifier.fillMaxWidth(0.5f).height(24.dp))
                    Skeleton(Modifier.fillMaxWidth(0.7f).height(14.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
                    repeat(3) { Skeleton(Modifier.weight(1f).height(86.dp), shape = Shapes.Tile) }
                }
                Skeleton(Modifier.fillMaxWidth().height(140.dp), shape = Shapes.Card)
                Skeleton(Modifier.fillMaxWidth().height(Dimens.ButtonHeight), shape = Shapes.Button)
            }
        }
    }
}

/** Asks before deleting, because the plant's care history goes with it. */
@Composable
private fun DeletePlantDialog(
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Card,
        title = { Text(stringResource(Res.string.plant_delete_title, name), color = Forest) },
        text = { Text(stringResource(Res.string.plant_delete_body), color = InkSoft) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.plant_delete_confirm), color = Danger)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.plant_delete_keep), color = Forest)
            }
        },
    )
}
