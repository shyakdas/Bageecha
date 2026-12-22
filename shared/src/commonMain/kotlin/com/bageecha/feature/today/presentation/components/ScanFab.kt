@file:Suppress("MagicNumber")

package com.bageecha.feature.today.presentation.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.bageecha.resources.Res
import com.bageecha.resources.today_scan
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.motion.pressScale
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.OnLime
import org.jetbrains.compose.resources.stringResource

/** The round lime scan button, with a soft pulse ring behind it. */
@Composable
fun ScanFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(modifier.size(76.dp), contentAlignment = Alignment.Center) {
        if (motionEnabled()) {
            val pulse by rememberInfiniteTransition(label = "fabPulse").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1_800), RepeatMode.Restart),
                label = "fabPulseProgress",
            )
            Box(
                Modifier
                    .size(64.dp)
                    .graphicsLayer {
                        val scale = 0.85f + pulse * 0.6f
                        scaleX = scale
                        scaleY = scale
                        alpha = 0.55f * (1f - pulse)
                    }
                    .background(Lime, CircleShape),
            )
        }
        Surface(
            onClick = onClick,
            modifier = Modifier.size(64.dp).softShadow(CircleShape, 12.dp).pressScale(interaction),
            shape = CircleShape,
            color = Lime,
            interactionSource = interaction,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.CenterFocusWeak,
                    contentDescription = stringResource(Res.string.today_scan),
                    tint = OnLime,
                )
            }
        }
    }
}
