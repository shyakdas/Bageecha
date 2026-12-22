@file:Suppress("MagicNumber")

package com.bageecha.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.resources.Res
import com.bageecha.resources.ai_wait_busy
import com.bageecha.resources.ai_wait_looking
import com.bageecha.resources.ai_wait_still
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Shapes
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

/** How long Gemini has been looking at a photo, as the waiting message tells it. */
enum class AiWaitStage { Looking, StillLooking, Busy }

/** When the waiting message moves on: a photo answer usually comes within a few seconds. */
object AiWait {
    /** After this, the message says it can take a few seconds. */
    const val STILL_LOOKING_MILLIS = 4_000L

    /** After this, Gemini is most likely busy and being asked again (see `GeminiModels`). */
    const val BUSY_MILLIS = 10_000L

    /** How often the waiting message checks the time. */
    const val TICK_MILLIS = 500L

    fun stageAfter(elapsedMillis: Long): AiWaitStage = when {
        elapsedMillis >= BUSY_MILLIS -> AiWaitStage.Busy
        elapsedMillis >= STILL_LOOKING_MILLIS -> AiWaitStage.StillLooking
        else -> AiWaitStage.Looking
    }
}

/** The waiting stage for the photo [key], starting again for a new photo. */
@Composable
fun rememberAiWaitStage(key: Any?): AiWaitStage {
    var stage by remember(key) { mutableStateOf(AiWaitStage.Looking) }
    LaunchedEffect(key) {
        var elapsed = 0L
        while (stage != AiWaitStage.Busy) {
            delay(AiWait.TICK_MILLIS)
            elapsed += AiWait.TICK_MILLIS
            stage = AiWait.stageAfter(elapsed)
        }
    }
    return stage
}

/** What the AI is doing while it looks at a photo; read out when it changes. */
@Composable
fun AiWaitingText(
    stage: AiWaitStage,
    modifier: Modifier = Modifier,
) {
    val announced = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    if (motionEnabled()) {
        Crossfade(stage, announced, label = "aiWait") { shown -> AiWaitingLine(shown) }
    } else {
        Box(announced) { AiWaitingLine(stage) }
    }
}

@Composable
private fun AiWaitingLine(stage: AiWaitStage) {
    val text = when (stage) {
        AiWaitStage.Looking -> Res.string.ai_wait_looking
        AiWaitStage.StillLooking -> Res.string.ai_wait_still
        AiWaitStage.Busy -> Res.string.ai_wait_busy
    }
    Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = InkSoft)
}

/** The photo being checked, dimmed, with a spinner over it (a still ring when motion is cut down). */
@Composable
fun AiWaitingPhoto(
    photo: ByteArray,
    modifier: Modifier = Modifier,
) {
    val image = remember(photo) { runCatching { photo.decodeToImageBitmap() }.getOrNull() }
    Box(modifier.clip(Shapes.Tile).background(LeafWash), contentAlignment = Alignment.Center) {
        if (image != null) {
            Image(
                image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.45f),
            )
        }
        Box(Modifier.size(40.dp).background(Card, CircleShape), contentAlignment = Alignment.Center) {
            if (motionEnabled()) {
                CircularProgressIndicator(color = Leaf, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
            } else {
                CircularProgressIndicator(
                    progress = { 0.3f },
                    color = Leaf,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
