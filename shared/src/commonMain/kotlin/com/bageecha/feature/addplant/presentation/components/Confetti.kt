@file:Suppress("MagicNumber")

package com.bageecha.feature.addplant.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.ConfettiColors
import kotlin.random.Random

/** A one-off burst of leaf-coloured confetti from the bottom centre. */
@Composable
fun ConfettiBurst(modifier: Modifier = Modifier) {
    if (!motionEnabled()) return
    val progress = remember { Animatable(0f) }
    val pieces = remember {
        val random = Random(SEED)
        List(PIECES) {
            Piece(
                dx = random.nextFloat() * 2f - 1f,
                dy = 0.3f + random.nextFloat() * 0.7f,
                spin = random.nextFloat() * 720f - 360f,
                color = ConfettiColors[it % ConfettiColors.size],
            )
        }
    }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(1_100, easing = FastOutSlowInEasing)) }
    Canvas(modifier) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val origin = Offset(size.width / 2f, size.height * 0.85f)
        val piece = Size(8.dp.toPx(), 12.dp.toPx())
        pieces.forEach { p ->
            val position = origin + Offset(p.dx * size.width * 0.45f * t, -p.dy * size.height * 0.6f * t)
            rotate(p.spin * t, position) {
                drawRect(p.color.copy(alpha = 1f - t), topLeft = position, size = piece)
            }
        }
    }
}

private data class Piece(val dx: Float, val dy: Float, val spin: Float, val color: Color)

private const val PIECES = 16
private const val SEED = 7
