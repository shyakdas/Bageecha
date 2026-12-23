@file:Suppress("MagicNumber")

package com.bageecha.feature.talk.presentation.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.talk.presentation.ChatMessage
import com.bageecha.resources.Res
import com.bageecha.resources.a11y_you_said
import com.bageecha.resources.ai_gemini_cloud
import com.bageecha.resources.state_try_again
import com.bageecha.resources.talk_failed
import com.bageecha.resources.talk_photo_sent
import com.bageecha.resources.talk_reminder_set
import com.bageecha.resources.talk_typing
import com.bageecha.ui.components.AiBadge
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.photo.rememberJpegBitmap
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** The owner's bubbles sit right in deep green; AI bubbles sit left in white with the AI badge. */
@Composable
fun ChatBubble(
    message: ChatMessage,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.fillMaxWidth(),
        contentAlignment = if (message.fromOwner) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        val shape = if (message.fromOwner) OwnerShape else AiShape
        val saidWords = stringResource(Res.string.a11y_you_said, message.text)
        val photoNote = stringResource(Res.string.talk_photo_sent)
        val youSaid = if (message.photo != null) "$saidWords. $photoNote" else saidWords
        Column(
            modifier = Modifier
                .widthIn(max = 300.dp)
                // Each bubble is one stop; the owner's own bubbles say who wrote them.
                .then(
                    if (message.fromOwner && !message.failed) {
                        Modifier.clearAndSetSemantics { contentDescription = youSaid }
                    } else {
                        Modifier.semantics(mergeDescendants = true) {}
                    },
                )
                .then(if (message.fromOwner) Modifier else Modifier.softShadow(shape, 2.dp))
                .background(if (message.fromOwner) ForestFill else Card, shape)
                .padding(horizontal = Dimens.Gap16, vertical = Dimens.Gap12),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap8),
        ) {
            if (message.failed) {
                FailedAnswer(onRetry)
            } else {
                if (!message.fromOwner) AiBadge(stringResource(Res.string.ai_gemini_cloud))
                message.photo?.let { SentPhoto(it, photoNote) }
                Text(
                    message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.fromOwner) Color.White else Ink,
                )
                message.reminderSet?.let { ReminderCard(it) }
            }
        }
    }
}

/** The photo the owner sent with their question, small, above its words. */
@Composable
private fun SentPhoto(
    jpeg: ByteArray,
    description: String,
) {
    val image = rememberJpegBitmap(jpeg) ?: return
    Image(
        image,
        contentDescription = description,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(width = 200.dp, height = 150.dp).clip(RoundedCornerShape(14.dp)),
    )
}

/** The helper couldn't answer: say so plainly, with a way to ask again. */
@Composable
private fun FailedAnswer(onRetry: () -> Unit) {
    Text(
        stringResource(Res.string.talk_failed),
        style = MaterialTheme.typography.bodyMedium,
        color = CareInk,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    TextButton(onClick = onRetry, contentPadding = PaddingValues(0.dp)) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Leaf, modifier = Modifier.size(Dimens.IconSmall))
        Text(
            stringResource(Res.string.state_try_again),
            style = MaterialTheme.typography.labelMedium,
            color = Leaf,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

@Composable
private fun ReminderCard(time: String) {
    Row(
        Modifier.background(LeafWash, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Rounded.Alarm, contentDescription = null, tint = Leaf, modifier = Modifier.size(Dimens.IconSmall))
        Text(
            stringResource(Res.string.talk_reminder_set, time),
            style = MaterialTheme.typography.labelMedium,
            color = Leaf,
        )
    }
}

/** Three dots that bounce while the helper writes. */
@Composable
fun TypingDots(modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.talk_typing)
    val phase by rememberInfiniteTransition(label = "typing").animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Restart),
        label = "typingPhase",
    )
    Row(
        modifier
            .background(Card, AiShape)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(3) { index ->
            val lift = (1f - abs(phase - index - 0.5f)).coerceIn(0f, 1f)
            Box(
                Modifier
                    .size(8.dp)
                    .graphicsLayer {
                        translationY = -lift * 6.dp.toPx()
                        alpha = 0.4f + lift * 0.6f
                    }
                    .background(InkMuted, CircleShape),
            )
        }
    }
}

private val OwnerShape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
private val AiShape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
