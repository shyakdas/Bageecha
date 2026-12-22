@file:Suppress("MagicNumber")

package com.bageecha.feature.scan.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.assistant.domain.ScanMode
import com.bageecha.feature.scan.presentation.ScanUiState
import com.bageecha.feature.scan.presentation.components.ScanResultSheet
import com.bageecha.feature.scan.presentation.components.ScanViewfinder
import com.bageecha.resources.Res
import com.bageecha.resources.action_close
import com.bageecha.resources.ai_check_on_phone
import com.bageecha.resources.scan_again
import com.bageecha.resources.scan_checking
import com.bageecha.resources.scan_done
import com.bageecha.resources.scan_flash
import com.bageecha.resources.scan_mode_health
import com.bageecha.resources.scan_mode_identify
import com.bageecha.resources.scan_mode_sticker
import com.bageecha.resources.scan_title_health
import com.bageecha.resources.scan_title_identify
import com.bageecha.resources.scan_title_sticker
import com.bageecha.ui.components.AiBadge
import com.bageecha.ui.components.AiBadgeTone
import com.bageecha.ui.components.AiComingSoon
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.motion.pressScale
import com.bageecha.ui.theme.CameraDark
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.MintInk
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Point the phone at a plant: health check, name it, or read its sticker. */
@Composable
fun ScanScreen(
    state: ScanUiState,
    onClose: () -> Unit,
    onModeSelected: (ScanMode) -> Unit,
    onCheckAgain: () -> Unit,
    onToggleFlash: () -> Unit,
    onSeeWhatToDo: (String) -> Unit,
    onAsk: (String) -> Unit,
    onOpenPlus: () -> Unit,
) {
    if (!state.isAvailable) {
        Column(Modifier.fillMaxSize().background(Paper).statusBarsPadding().padding(Dimens.Gap16)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
            ) {
                BackButton(onClick = onClose)
                Text(
                    stringResource(Res.string.scan_title_health),
                    style = MaterialTheme.typography.titleMedium,
                    color = Forest,
                )
            }
            AiComingSoon(onClose, Modifier.weight(1f).padding(horizontal = Dimens.Gap4))
        }
        return
    }
    Box(Modifier.fillMaxSize().background(CameraDark)) {
        ScanViewfinder(
            checking = state.isChecking,
            marks = state.result?.marks.orEmpty(),
            modifier = Modifier.fillMaxSize(),
        )
        ScanTopBar(state, onClose, onToggleFlash, Modifier.align(Alignment.TopCenter))
        ScanControls(state.mode, onModeSelected, onCheckAgain, Modifier.align(Alignment.BottomCenter))
        AnimatedVisibility(
            visible = state.result != null,
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 300f)) { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            state.result?.let { result ->
                ScanResultSheet(
                    result = result,
                    onSeeWhatToDo = { onSeeWhatToDo(result.plantId) },
                    onAsk = { onAsk(result.plantId) },
                    onOpenPlus = onOpenPlus,
                )
            }
        }
    }
}

@Composable
private fun ScanTopBar(
    state: ScanUiState,
    onClose: () -> Unit,
    onToggleFlash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().statusBarsPadding().padding(Dimens.Gap16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        GlassButton(onClick = onClose, label = stringResource(Res.string.action_close)) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(titleFor(state.mode)),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            AiBadge(
                stringResource(Res.string.ai_check_on_phone),
                tone = AiBadgeTone.Dark,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            val status = if (state.isChecking) {
                stringResource(Res.string.scan_checking, state.progress)
            } else {
                stringResource(Res.string.scan_done)
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MintInk)
        }
        GlassButton(
            onClick = onToggleFlash,
            label = stringResource(Res.string.scan_flash),
            selected = state.flashOn,
        ) {
            Icon(
                if (state.flashOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                contentDescription = null,
                tint = if (state.flashOn) OnLime else Color.White,
            )
        }
    }
}

@Composable
private fun ScanControls(
    mode: ScanMode,
    onModeSelected: (ScanMode) -> Unit,
    onCheckAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = Dimens.Gap24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap20),
    ) {
        Row(
            Modifier.background(Color.White.copy(alpha = 0.12f), Shapes.Pill).padding(4.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ScanMode.entries.forEach { option ->
                val selected = option == mode
                Surface(
                    onClick = { onModeSelected(option) },
                    shape = Shapes.Pill,
                    color = if (selected) Lime else Color.Transparent,
                    modifier = Modifier.semantics {
                        role = Role.RadioButton
                        this.selected = selected
                    },
                ) {
                    Text(
                        stringResource(modeLabel(option)),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) OnLime else Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
        val interaction = remember { MutableInteractionSource() }
        val againLabel = stringResource(Res.string.scan_again)
        Surface(
            onClick = onCheckAgain,
            shape = CircleShape,
            color = Color.White,
            interactionSource = interaction,
            modifier = Modifier
                .size(76.dp)
                .border(4.dp, Lime, CircleShape)
                .pressScale(interaction)
                .semantics { contentDescription = againLabel },
        ) {}
    }
}

@Composable
private fun GlassButton(
    onClick: () -> Unit,
    label: String,
    selected: Boolean = false,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = Shapes.Small,
        color = if (selected) Lime else Color.White.copy(alpha = 0.14f),
        modifier = Modifier.size(44.dp).semantics { contentDescription = label },
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

private fun titleFor(mode: ScanMode): StringResource = when (mode) {
    ScanMode.Health -> Res.string.scan_title_health
    ScanMode.Identify -> Res.string.scan_title_identify
    ScanMode.Sticker -> Res.string.scan_title_sticker
}

private fun modeLabel(mode: ScanMode): StringResource = when (mode) {
    ScanMode.Health -> Res.string.scan_mode_health
    ScanMode.Identify -> Res.string.scan_mode_identify
    ScanMode.Sticker -> Res.string.scan_mode_sticker
}
