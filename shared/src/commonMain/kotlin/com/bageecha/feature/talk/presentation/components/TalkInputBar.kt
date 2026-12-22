@file:Suppress("MagicNumber")

package com.bageecha.feature.talk.presentation.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.resources.Res
import com.bageecha.resources.talk_ask_hint
import com.bageecha.resources.talk_listening
import com.bageecha.resources.talk_send
import com.bageecha.resources.talk_start
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Outline
import org.jetbrains.compose.resources.stringResource

/** Voice first: tap the mic, speak in any of the 11 languages, tap again to send. */
@Composable
fun TalkInputBar(
    isListening: Boolean,
    heard: String,
    onMicTapped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Card, RoundedCornerShape(26.dp))
            .border(if (isListening) 2.dp else 1.dp, if (isListening) Leaf else Outline, RoundedCornerShape(26.dp))
            .padding(start = Dimens.Gap16, top = 8.dp, bottom = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        Column(Modifier.weight(1f)) {
            if (isListening) {
                Text(
                    heard.ifEmpty { stringResource(Res.string.talk_listening) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Forest,
                )
                Waveform(Modifier.padding(top = 6.dp))
            } else {
                Text(
                    stringResource(Res.string.talk_ask_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                )
            }
        }
        MicButton(isListening, onMicTapped)
    }
}

@Composable
private fun MicButton(
    isListening: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(if (isListening) Res.string.talk_send else Res.string.talk_start)
    Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
        if (isListening && motionEnabled()) {
            val pulse by rememberInfiniteTransition(label = "mic").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1_200), RepeatMode.Restart),
                label = "micPulse",
            )
            Box(
                Modifier
                    .size(60.dp)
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
            shape = CircleShape,
            color = if (isListening) Lime else ForestFill,
            modifier = Modifier.size(56.dp).semantics { contentDescription = label },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (isListening) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = if (isListening) OnLime else Color.White,
                )
            }
        }
    }
}

@Composable
private fun Waveform(modifier: Modifier = Modifier) {
    val time by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "waveTime",
    )
    Row(
        modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(BARS) { index ->
            val level = ((index * 37 % 10) / 10f) * time + 0.2f
            Box(Modifier.width(3.dp).height((18 * level.coerceIn(0.2f, 1f)).dp).background(Leaf, CircleShape))
        }
    }
}

private const val BARS = 22
