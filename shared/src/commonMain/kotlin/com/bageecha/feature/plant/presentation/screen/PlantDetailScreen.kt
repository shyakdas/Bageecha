@file:Suppress("MagicNumber")

package com.bageecha.feature.plant.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.plant.presentation.PlantDetailUiState
import com.bageecha.feature.plant.presentation.components.CareHistory
import com.bageecha.feature.plant.presentation.components.CarePlanCard
import com.bageecha.feature.plant.presentation.components.HistoryRow
import com.bageecha.feature.plant.presentation.components.PlantStats
import com.bageecha.resources.Res
import com.bageecha.resources.plant_history
import com.bageecha.resources.plant_just_now
import com.bageecha.resources.plant_sticker
import com.bageecha.resources.plant_stop
import com.bageecha.resources.plant_subtitle
import com.bageecha.resources.plant_talk
import com.bageecha.resources.plant_voice_note
import com.bageecha.resources.plant_voice_note_saved
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.components.tone
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Danger
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** One plant: its care at a glance, what the last check found, and its history. */
@Composable
fun PlantDetailScreen(
    state: PlantDetailUiState,
    onBack: () -> Unit,
    onTalk: () -> Unit,
    onToggleStep: (Int) -> Unit,
    onToggleRecording: () -> Unit,
) {
    val plant = state.plant
    if (plant == null) {
        Box(Modifier.fillMaxSize().background(Paper), contentAlignment = Alignment.Center) {
            if (state.isLoading) CircularProgressIndicator(color = Leaf)
        }
        return
    }
    Column(Modifier.fillMaxSize().background(Paper).verticalScroll(rememberScrollState())) {
        PlantHero(plant, onBack)
        Column(
            modifier = Modifier
                .offset(y = (-28).dp)
                .background(Paper, Shapes.Sheet)
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.Gap24),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        ) {
            Column(Modifier.riseIn(0)) {
                Text(plant.name, style = MaterialTheme.typography.displaySmall, color = Forest)
                Text(
                    stringResource(Res.string.plant_subtitle, plant.bedName, plant.place, plant.lastCare),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft,
                )
            }
            PlantStats(plant, Modifier.riseIn(1))
            plant.diagnosis?.let { diagnosis ->
                CarePlanCard(diagnosis, state.doneSteps, onToggleStep, Modifier.riseIn(2))
            }
            ActionRow(state, onTalk, onToggleRecording, Modifier.riseIn(3))
            Text(stringResource(Res.string.plant_history), style = MaterialTheme.typography.titleLarge, color = Forest)
            CareHistory(historyRows(state, plant), Modifier.riseIn(4))
        }
    }
}

@Composable
private fun PlantHero(
    plant: Plant,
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
            BackButton(onClick = onBack, containerColor = Color.White.copy(alpha = 0.8f))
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
                        tint = Forest,
                        modifier = Modifier.size(Dimens.IconSmall),
                    )
                    Text(
                        stringResource(Res.string.plant_sticker, sticker),
                        style = MaterialTheme.typography.labelMedium,
                        color = Forest,
                    )
                }
            }
        }
        PlantArt(
            plant.kind,
            size = 250.dp,
            swaying = true,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp).riseIn(0, 80f),
        )
    }
}

@Composable
private fun ActionRow(
    state: PlantDetailUiState,
    onTalk: () -> Unit,
    onToggleRecording: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12)) {
        PrimaryButton(onClick = onTalk, modifier = Modifier.weight(1f)) {
            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
            Text(stringResource(Res.string.plant_talk), maxLines = 1)
        }
        if (state.isRecording) {
            PrimaryButton(onClick = onToggleRecording, modifier = Modifier.weight(1f), containerColor = Danger) {
                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
                Text(stringResource(Res.string.plant_stop, twoDigits(state.recordingSeconds)), maxLines = 1)
            }
        } else {
            SecondaryButton(onClick = onToggleRecording, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
                Text(stringResource(Res.string.plant_voice_note), maxLines = 1)
            }
        }
    }
}

@Composable
private fun historyRows(
    state: PlantDetailUiState,
    plant: Plant,
): List<HistoryRow> {
    val noteTitle = stringResource(Res.string.plant_voice_note_saved)
    val notes = state.voiceNotes.map { note ->
        HistoryRow(noteTitle, stringResource(Res.string.plant_just_now, twoDigits(note.seconds)), CareEventType.Note)
    }
    return notes + plant.history.map { HistoryRow(it.title, it.time, it.type) }
}

private fun twoDigits(seconds: Int): String = seconds.toString().padStart(2, '0')
