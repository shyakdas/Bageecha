@file:Suppress("MagicNumber")

package com.bageecha.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** A soft spring, close to the prototype's `spring(1, 80, 13, 0)`. */
fun <T> gentleSpring() = spring<T>(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)

/** A bouncy spring for badges and ticks, close to `spring(1, 130, 10, 0)`. */
fun <T> bouncySpring() = spring<T>(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)

/**
 * Rises and fades the element in when it first appears. [index] staggers a column of elements so
 * they arrive one after another, as in the prototype.
 */
fun Modifier.riseIn(index: Int = 0, distance: Float = 26f): Modifier = composed {
    if (!motionEnabled()) return@composed this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(STAGGER_START_MILLIS + index * STAGGER_STEP_MILLIS)
        progress.animateTo(1f, gentleSpring())
    }
    graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * distance.dp.toPx()
    }
}

/** A plant swaying in a light breeze, pivoting at its pot. */
fun Modifier.sway(degrees: Float = 2.5f, periodMillis: Int = 2_500): Modifier = composed {
    if (!motionEnabled()) return@composed this
    val angle by rememberInfiniteTransition(label = "sway").animateFloat(
        initialValue = -degrees,
        targetValue = degrees,
        animationSpec = infiniteRepeatable(tween(periodMillis), RepeatMode.Reverse),
        label = "swayAngle",
    )
    graphicsLayer {
        transformOrigin = TransformOrigin(0.5f, 1f)
        rotationZ = angle
    }
}

/** Gentle up-and-down float, for the welcome sun and loose leaves. */
fun Modifier.bob(distance: Float = 6f, periodMillis: Int = 3_000): Modifier = composed {
    if (!motionEnabled()) return@composed this
    val offset by rememberInfiniteTransition(label = "bob").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMillis), RepeatMode.Reverse),
        label = "bobOffset",
    )
    graphicsLayer { translationY = -offset * distance.dp.toPx() }
}

/** Shrinks a control a little while it is pressed, with a springy release. */
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && motionEnabled()) PRESSED_SCALE else 1f,
        animationSpec = bouncySpring(),
        label = "pressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

private const val STAGGER_START_MILLIS = 60L
private const val STAGGER_STEP_MILLIS = 65L
private const val PRESSED_SCALE = 0.95f
