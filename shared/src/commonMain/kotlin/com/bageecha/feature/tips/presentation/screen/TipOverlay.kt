package com.bageecha.feature.tips.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bageecha.feature.tips.domain.TipButton
import com.bageecha.feature.tips.domain.TipGuide
import com.bageecha.feature.tips.domain.TipId
import com.bageecha.feature.tips.domain.TipStep
import com.bageecha.feature.tips.presentation.TipHost
import com.bageecha.feature.tips.presentation.TipsUiState
import com.bageecha.feature.tips.presentation.components.CoachMark
import kotlinx.coroutines.delay

/**
 * Drawn once over the whole app: the coach mark for the current tip, around the first of its
 * targets that is on screen. It waits a moment after a target appears, so the screen has finished
 * sliding in before the spotlight lands on it.
 */
@Composable
fun TipOverlay(
    state: TipsUiState,
    host: TipHost,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onTargetUsed: (TipId) -> Unit,
) {
    val step = state.step
    val target = step?.targets?.firstOrNull { host.bounds(it) != null }
    var settled by remember { mutableStateOf<Pair<TipStep, TipId>?>(null) }
    LaunchedEffect(step, target) {
        settled = null
        if (step != null && target != null) {
            delay(SETTLE_MILLIS)
            settled = step to target
        }
    }
    if (step == null || target == null || settled != (step to target)) return
    val bounds = host.bounds(target) ?: return

    val useTarget = {
        if (host.use(target)) onTargetUsed(target) else onNext()
    }
    val button = TipGuide.buttonFor(target, state.stepAlreadyDone)
    CoachMark(
        step = step,
        target = target,
        targetBounds = bounds,
        button = button,
        stepNumber = state.stepNumber,
        stepCount = state.stepCount,
        isLastStep = state.isLastStep,
        onPrimary = if (button == TipButton.ShowMe) useTarget else onNext,
        onSkip = onSkip,
        onTargetTap = useTarget,
    )
}

private const val SETTLE_MILLIS = 450L
