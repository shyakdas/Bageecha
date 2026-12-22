@file:Suppress("MagicNumber")

package com.bageecha.feature.tips.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.bageecha.feature.tips.domain.TipButton
import com.bageecha.feature.tips.domain.TipId
import com.bageecha.feature.tips.domain.TipStep
import com.bageecha.resources.Res
import com.bageecha.resources.tips_add_plant_body
import com.bageecha.resources.tips_add_plant_tab_body
import com.bageecha.resources.tips_add_plant_title
import com.bageecha.resources.tips_got_it
import com.bageecha.resources.tips_health_body
import com.bageecha.resources.tips_health_tab_body
import com.bageecha.resources.tips_health_title
import com.bageecha.resources.tips_next
import com.bageecha.resources.tips_not_now
import com.bageecha.resources.tips_reminder_body
import com.bageecha.resources.tips_reminder_tab_body
import com.bageecha.resources.tips_reminder_title
import com.bageecha.resources.tips_show_me
import com.bageecha.resources.tips_skip
import com.bageecha.resources.tips_step
import com.bageecha.resources.tips_today_list_body
import com.bageecha.resources.tips_today_tab_body
import com.bageecha.resources.tips_today_title
import com.bageecha.resources.tips_today_water_body
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max
import kotlin.math.min

/**
 * One coach mark: the screen dimmed except for a rounded spotlight around [targetBounds] (in the
 * app's root coordinates), a lime ring that softly pulses around it, and a large card above or below
 * it with one short sentence, the step count and big buttons. Touches outside the card and the
 * spotlight are held back, so the person can't tap something else by mistake; a tap inside the
 * spotlight calls [onTargetTap].
 */
@Composable
fun CoachMark(
    step: TipStep,
    target: TipId,
    targetBounds: Rect,
    button: TipButton,
    stepNumber: Int,
    stepCount: Int,
    isLastStep: Boolean,
    onPrimary: () -> Unit,
    onSkip: () -> Unit,
    onTargetTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animate = motionEnabled()
    val fade = remember(step, target) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(fade, animate) { if (animate) fade.animateTo(1f, tween(FADE_MILLIS)) }
    // Read only while drawing, so the pulse redraws the ring without recomposing the card.
    val pulse: State<Float>? = if (animate) {
        rememberInfiniteTransition(label = "coachPulse").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Restart),
            label = "coachPulseProgress",
        )
    } else {
        null
    }
    Box(modifier.fillMaxSize().graphicsLayer { alpha = fade.value }) {
        Canvas(Modifier.fillMaxSize()) { drawSpotlight(targetBounds, pulse?.value) }
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(targetBounds, onTargetTap) {
                    val hole = targetBounds.inflate(HOLE_PADDING.dp.toPx())
                    detectTapGestures { offset -> if (hole.contains(offset)) onTargetTap() }
                },
        )
        CardBesideTarget(targetBounds) {
            CoachCard(step, target, button, stepNumber, stepCount, isLastStep, onPrimary, onSkip)
        }
    }
}

/** Dims everything but a rounded hole around the target, and rings the hole in lime. */
private fun DrawScope.drawSpotlight(target: Rect, pulse: Float?) {
    val hole = target.inflate(HOLE_PADDING.dp.toPx())
    val corner = CornerRadius(HOLE_CORNER.dp.toPx())
    val scrim = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(Offset.Zero, size))
        addRoundRect(RoundRect(hole, corner))
    }
    drawPath(scrim, ScrimColor)
    drawRoundRect(
        color = Lime,
        topLeft = hole.topLeft,
        size = hole.size,
        cornerRadius = corner,
        style = Stroke(RING_WIDTH.dp.toPx()),
    )
    if (pulse != null) {
        val grow = pulse * PULSE_GROW.dp.toPx()
        val outer = hole.inflate(grow)
        drawRoundRect(
            color = Lime.copy(alpha = (1f - pulse) * PULSE_ALPHA),
            topLeft = outer.topLeft,
            size = Size(outer.width, outer.height),
            cornerRadius = CornerRadius(corner.x + grow),
            style = Stroke(RING_WIDTH.dp.toPx()),
        )
    }
}

/**
 * Places the card centred across the screen, below the target when it fits there and above it
 * otherwise, kept clear of the status and navigation bars. Centred, so it reads the same in Urdu.
 */
@Composable
private fun CardBesideTarget(
    target: Rect,
    content: @Composable () -> Unit,
) {
    val insets = WindowInsets.safeDrawing
    Layout(content = content, modifier = Modifier.fillMaxSize()) { measurables, constraints ->
        val screenWidth = constraints.maxWidth
        val screenHeight = constraints.maxHeight
        val margin = Dimens.Gap16.roundToPx()
        val gap = (HOLE_PADDING + CARD_GAP).dp.roundToPx()
        val top = insets.getTop(this) + margin
        val bottom = screenHeight - insets.getBottom(this) - margin
        val width = min(screenWidth - 2 * margin, CARD_MAX_WIDTH.dp.roundToPx()).coerceAtLeast(0)
        val card = measurables.first().measure(
            Constraints(minWidth = width, maxWidth = width, maxHeight = max(0, bottom - top)),
        )
        val below = target.bottom.toInt() + gap
        val above = target.top.toInt() - gap - card.height
        val y = when {
            below + card.height <= bottom -> below
            above >= top -> above
            bottom - target.bottom >= target.top - top -> bottom - card.height
            else -> top
        }.coerceIn(top, max(top, bottom - card.height))
        layout(screenWidth, screenHeight) { card.place((screenWidth - card.width) / 2, y) }
    }
}

@Composable
private fun CoachCard(
    step: TipStep,
    target: TipId,
    button: TipButton,
    stepNumber: Int,
    stepCount: Int,
    isLastStep: Boolean,
    onPrimary: () -> Unit,
    onSkip: () -> Unit,
) {
    Surface(
        shape = Shapes.Card,
        color = Card,
        modifier = Modifier.softShadow(Shapes.Card).semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(Dimens.Gap20),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
        ) {
            Text(
                stringResource(Res.string.tips_step, stepNumber, stepCount),
                style = MaterialTheme.typography.titleMedium,
                color = InkSoft,
            )
            Text(
                stringResource(step.title),
                style = MaterialTheme.typography.titleLarge,
                color = Forest,
                modifier = Modifier.asHeading(),
            )
            Text(stringResource(bodyFor(step, target)), style = MaterialTheme.typography.bodyLarge, color = Ink)
            PrimaryButton(onClick = onPrimary, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(button.label))
            }
            SecondaryButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (isLastStep) Res.string.tips_not_now else Res.string.tips_skip))
            }
        }
    }
}

private val TipStep.title: StringResource
    get() = when (this) {
        TipStep.AddPlant -> Res.string.tips_add_plant_title
        TipStep.Reminder -> Res.string.tips_reminder_title
        TipStep.TodayList -> Res.string.tips_today_title
        TipStep.HealthCheck -> Res.string.tips_health_title
    }

private val TipButton.label: StringResource
    get() = when (this) {
        TipButton.ShowMe -> Res.string.tips_show_me
        TipButton.GotIt -> Res.string.tips_got_it
        TipButton.Next -> Res.string.tips_next
    }

/** One plain sentence for what the spotlight is on: the button itself, or the tab that leads to it. */
private fun bodyFor(step: TipStep, target: TipId): StringResource = when (target) {
    TipId.AddPlant -> Res.string.tips_add_plant_body
    TipId.TabGarden -> Res.string.tips_add_plant_tab_body
    TipId.AddReminder -> Res.string.tips_reminder_body
    TipId.TabReminders -> Res.string.tips_reminder_tab_body
    TipId.MarkWatered -> Res.string.tips_today_water_body
    TipId.TodayList -> Res.string.tips_today_list_body
    TipId.HealthCheck -> Res.string.tips_health_body
    TipId.TabToday -> todayTabBody(step)
}

/** The Today tab leads to two steps: today's list, and the camera button for a sick plant. */
private fun todayTabBody(step: TipStep): StringResource =
    if (step == TipStep.HealthCheck) Res.string.tips_health_tab_body else Res.string.tips_today_tab_body

private val ScrimColor = Color.Black.copy(alpha = 0.72f)
private const val HOLE_PADDING = 8
private const val HOLE_CORNER = 20
private const val RING_WIDTH = 3
private const val PULSE_GROW = 10
private const val PULSE_ALPHA = 0.8f
private const val CARD_GAP = 12
private const val CARD_MAX_WIDTH = 440
private const val FADE_MILLIS = 260
private const val PULSE_MILLIS = 1_600
