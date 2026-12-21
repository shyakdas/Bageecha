@file:Suppress("MagicNumber")

package com.bageecha.feature.scan.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.resources.Res
import com.bageecha.resources.scan_camera_preview
import com.bageecha.ui.motion.bouncySpring
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.CameraDark
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * Stand-in for the camera: a leaf on a dark background, a sweeping scan band and a dot grid while
 * the check runs, then pins on what was found. CameraX / AVFoundation replace it later.
 */
@Composable
fun ScanViewfinder(
    checking: Boolean,
    marks: List<String>,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.scan_camera_preview)
    BoxWithConstraints(
        modifier
            .background(Brush.verticalGradient(listOf(Color(0xFF173E2C), CameraDark)))
            .semantics { contentDescription = description },
    ) {
        val animate = motionEnabled() && checking
        val sweep by rememberInfiniteTransition(label = "scan").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1_200), RepeatMode.Reverse),
            label = "scanBand",
        )
        Canvas(Modifier.fillMaxSize()) {
            drawDots(if (animate) sweep else 0.5f)
            drawLeaf()
            if (animate) {
                val y = size.height * (0.15f + sweep * 0.6f)
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Lime.copy(alpha = 0.35f), Color.Transparent),
                        y - 40f,
                        y + 40f,
                    ),
                    topLeft = Offset(0f, y - 40f),
                    size = Size(size.width, 80f),
                )
            }
        }
        val spots = listOf(0.32f to 0.30f, 0.58f to 0.46f, 0.40f to 0.62f)
        marks.take(spots.size).forEachIndexed { index, label ->
            val (x, y) = spots[index]
            AnimatedVisibility(
                visible = !checking,
                enter = scaleIn(bouncySpring()) + fadeIn(),
                modifier = Modifier.offset(x = maxWidth * x, y = maxHeight * y),
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Forest,
                    modifier = Modifier.background(Lime, Shapes.Pill).padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

private fun DrawScope.drawDots(phase: Float) {
    val step = 36.dp.toPx()
    var y = step
    while (y < size.height) {
        var x = step
        while (x < size.width) {
            val distance = (Offset(x, y) - center).getDistance() / size.maxDimension
            val alpha = (0.08f + 0.25f * (1f - abs(distance - phase))).coerceIn(0f, 0.4f)
            drawCircle(Color.White.copy(alpha = alpha), radius = 1.6.dp.toPx(), center = Offset(x, y))
            x += step
        }
        y += step
    }
}

private fun DrawScope.drawLeaf() {
    val w = size.width
    val h = size.height
    val leaf = Path().apply {
        moveTo(w * 0.5f, h * 0.18f)
        cubicTo(w * 0.86f, h * 0.26f, w * 0.84f, h * 0.58f, w * 0.5f, h * 0.74f)
        cubicTo(w * 0.16f, h * 0.58f, w * 0.14f, h * 0.26f, w * 0.5f, h * 0.18f)
        close()
    }
    drawPath(leaf, Brush.verticalGradient(listOf(Color(0xFF5FAE58), Color(0xFFD9C24E)), h * 0.18f, h * 0.74f))
    drawPath(leaf, Lime.copy(alpha = 0.8f), style = Stroke(width = 2.dp.toPx()))
    drawLine(Color(0xFF2F6B2E), Offset(w * 0.5f, h * 0.2f), Offset(w * 0.5f, h * 0.8f), 3.dp.toPx(), StrokeCap.Round)
    listOf(0.32f, 0.42f, 0.52f, 0.62f).forEach { t ->
        drawLine(
            Color(0xFF2F6B2E),
            Offset(w * 0.5f, h * t),
            Offset(w * 0.3f, h * (t - 0.06f)),
            1.5.dp.toPx(),
            StrokeCap.Round,
        )
        drawLine(
            Color(0xFF2F6B2E),
            Offset(w * 0.5f, h * t),
            Offset(w * 0.7f, h * (t - 0.06f)),
            1.5.dp.toPx(),
            StrokeCap.Round,
        )
    }
}
