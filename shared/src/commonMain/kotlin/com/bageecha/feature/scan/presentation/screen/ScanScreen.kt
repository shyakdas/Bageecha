@file:Suppress("MagicNumber")

package com.bageecha.feature.scan.presentation.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.assistant.domain.AiProblem
import com.bageecha.feature.scan.presentation.HealthCheckState
import com.bageecha.feature.scan.presentation.PlantChoice
import com.bageecha.feature.scan.presentation.ScanUiState
import com.bageecha.feature.scan.presentation.components.HealthResult
import com.bageecha.resources.Res
import com.bageecha.resources.a11y_your_photo
import com.bageecha.resources.add_photo_not_plant
import com.bageecha.resources.add_photo_retake
import com.bageecha.resources.add_photo_take
import com.bageecha.resources.debug_ai_app_check
import com.bageecha.resources.debug_ai_bad_answer
import com.bageecha.resources.debug_ai_busy
import com.bageecha.resources.debug_ai_details
import com.bageecha.resources.debug_ai_not_set_up
import com.bageecha.resources.debug_ai_offline
import com.bageecha.resources.debug_ai_other
import com.bageecha.resources.scan_again
import com.bageecha.resources.scan_failed
import com.bageecha.resources.scan_intro_body
import com.bageecha.resources.scan_intro_title
import com.bageecha.resources.scan_title_health
import com.bageecha.resources.scan_which_plant
import com.bageecha.resources.state_try_again
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.AiWaitingPhoto
import com.bageecha.ui.components.AiWaitingText
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.ChoiceChip
import com.bageecha.ui.components.PlantPicture
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.rememberAiWaitStage
import com.bageecha.ui.debug.LocalShowDebugDetails
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

/**
 * The photo health check: take a photo, optionally say which plant it is, and Gemini says what is
 * wrong and how to fix it. [onTakePhoto] opens the camera.
 */
@Composable
fun ScanScreen(
    state: ScanUiState,
    onClose: () -> Unit,
    onTakePhoto: () -> Unit,
    onRetry: () -> Unit,
    onPlantPicked: (String) -> Unit,
    onSeeWhatToDo: (String) -> Unit,
    onAsk: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
    ) {
        Row(
            Modifier.padding(horizontal = Dimens.ScreenPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
        ) {
            BackButton(onClick = onClose)
            Text(
                stringResource(Res.string.scan_title_health),
                style = MaterialTheme.typography.headlineMedium,
                color = Forest,
                modifier = Modifier.asHeading(),
            )
        }
        if (state.plants.isNotEmpty()) {
            PlantPicker(state.plants, state.selectedPlantId, onPlantPicked, Modifier.riseIn(0))
        }
        CheckCard(state, onTakePhoto, onRetry, onSeeWhatToDo, onAsk, Modifier.riseIn(1))
    }
}

@Composable
private fun CheckCard(
    state: ScanUiState,
    onTakePhoto: () -> Unit,
    onRetry: () -> Unit,
    onSeeWhatToDo: (String) -> Unit,
    onAsk: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SoftCard(
        modifier.fillMaxWidth().padding(horizontal = Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        when (val check = state.check) {
            HealthCheckState.Idle -> Intro(onTakePhoto)

            is HealthCheckState.Looking -> {
                AiWaitingPhoto(check.photo, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
                AiWaitingText(rememberAiWaitStage(check.photo))
            }

            is HealthCheckState.Done -> {
                Photo(check.photo)
                val picked = state.plants.firstOrNull { it.id == state.selectedPlantId }
                HealthResult(
                    check = check.check,
                    subject = picked?.name ?: check.check.plantName,
                    onSeeWhatToDo = picked?.let { plant -> { onSeeWhatToDo(plant.id) } },
                    onAsk = picked?.let { plant -> { onAsk(plant.id) } },
                )
                PhotoAction(stringResource(Res.string.scan_again), onTakePhoto)
            }

            is HealthCheckState.NotAPlant -> {
                Photo(check.photo)
                Problem(stringResource(Res.string.add_photo_not_plant))
                PhotoAction(stringResource(Res.string.add_photo_retake), onTakePhoto)
            }

            is HealthCheckState.Failed -> {
                Photo(check.photo)
                Problem(stringResource(Res.string.scan_failed))
                if (LocalShowDebugDetails.current) FailureDetails(check)
                PrimaryButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
                    Text(stringResource(Res.string.state_try_again))
                }
                PhotoAction(stringResource(Res.string.add_photo_retake), onTakePhoto)
            }
        }
    }
}

@Composable
private fun Intro(onTakePhoto: () -> Unit) {
    Text(
        stringResource(Res.string.scan_intro_title),
        style = MaterialTheme.typography.titleMedium,
        color = Forest,
    )
    Text(
        stringResource(Res.string.scan_intro_body),
        style = MaterialTheme.typography.bodyMedium,
        color = InkSoft,
    )
    PrimaryButton(onClick = onTakePhoto, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
        Text(stringResource(Res.string.add_photo_take))
    }
}

/** Which of the owner's plants the photo shows; optional, and tapping the picked one clears it. */
@Composable
private fun PlantPicker(
    plants: List<PlantChoice>,
    selectedId: String?,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(
            stringResource(Res.string.scan_which_plant),
            style = MaterialTheme.typography.labelMedium,
            color = InkSoft,
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap8),
        ) {
            items(plants, key = { it.id }) { plant ->
                ChoiceChip(
                    text = plant.name,
                    selected = plant.id == selectedId,
                    onClick = { onPick(plant.id) },
                ) {
                    PlantPicture(
                        kind = plant.kind,
                        plantId = plant.id,
                        artSize = 26.dp,
                        modifier = Modifier.size(30.dp),
                        shape = CircleShape,
                    )
                }
            }
        }
    }
}

@Composable
private fun Photo(photo: ByteArray) {
    val image = remember(photo) { runCatching { photo.decodeToImageBitmap() }.getOrNull() }
    Box(
        Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(Shapes.Tile).background(LeafWash),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                image,
                contentDescription = stringResource(Res.string.a11y_your_photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun Problem(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = CareInk,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Debug builds only: the likeliest cause and the error itself, selectable so it can be copied. */
@Composable
private fun FailureDetails(failed: HealthCheckState.Failed) {
    val hint = when (failed.problem) {
        AiProblem.APP_CHECK -> stringResource(Res.string.debug_ai_app_check)
        AiProblem.NOT_SET_UP -> stringResource(Res.string.debug_ai_not_set_up)
        AiProblem.BUSY -> stringResource(Res.string.debug_ai_busy)
        AiProblem.OFFLINE -> stringResource(Res.string.debug_ai_offline)
        AiProblem.BAD_ANSWER -> stringResource(Res.string.debug_ai_bad_answer)
        AiProblem.OTHER -> stringResource(Res.string.debug_ai_other)
    }
    SelectionContainer {
        Text(
            stringResource(Res.string.debug_ai_details, hint, failed.detail),
            style = MaterialTheme.typography.bodySmall,
            color = InkSoft,
        )
    }
}

@Composable
private fun PhotoAction(
    label: String,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick) {
        Icon(
            Icons.Rounded.PhotoCamera,
            contentDescription = null,
            tint = Leaf,
            modifier = Modifier.size(Dimens.IconSmall),
        )
        Text(label, color = Leaf, modifier = Modifier.padding(start = 6.dp))
    }
}
