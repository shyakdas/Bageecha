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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.bageecha.resources.Res
import com.bageecha.resources.talk_add_photo
import com.bageecha.resources.talk_ask_hint
import com.bageecha.resources.talk_listening
import com.bageecha.resources.talk_send
import com.bageecha.resources.talk_start
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Outline
import org.jetbrains.compose.resources.stringResource

/**
 * Type a question in any of the 11 languages, or, where the phone can turn speech into text, tap
 * the mic and speak. While listening, the button sends what was heard. The camera button adds a
 * photo (from Bageecha's camera or the gallery) that goes with the next question; with a photo and
 * nothing typed, Send asks about the photo.
 */
@Composable
fun TalkInputBar(
    draft: String,
    isListening: Boolean,
    heard: String,
    canTalk: Boolean,
    onDraftChanged: (String) -> Unit,
    onSend: () -> Unit,
    onMicTapped: () -> Unit,
    modifier: Modifier = Modifier,
    hasPhoto: Boolean = false,
    onAddPhoto: (() -> Unit)? = null,
) {
    val showPhotoButton = onAddPhoto != null && !isListening
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Card, RoundedCornerShape(26.dp))
            .border(if (isListening) 2.dp else 1.dp, if (isListening) Leaf else Outline, RoundedCornerShape(26.dp))
            .padding(start = if (showPhotoButton) 6.dp else Dimens.Gap16, top = 8.dp, bottom = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap8),
    ) {
        if (showPhotoButton && onAddPhoto != null) AddPhotoButton(onAddPhoto)
        Column(Modifier.weight(1f)) {
            if (isListening) {
                Text(
                    heard.ifEmpty { stringResource(Res.string.talk_listening) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Forest,
                )
                Waveform(Modifier.padding(top = 6.dp))
            } else {
                QuestionField(draft, onDraftChanged, onSend)
            }
        }
        when {
            isListening -> RoundButton(
                icon = Icons.AutoMirrored.Rounded.Send,
                label = stringResource(Res.string.talk_send),
                highlighted = true,
                onClick = onMicTapped,
            )

            canTalk && draft.isBlank() && !hasPhoto -> RoundButton(
                icon = Icons.Rounded.Mic,
                label = stringResource(Res.string.talk_start),
                highlighted = false,
                onClick = onMicTapped,
            )

            else -> RoundButton(
                icon = Icons.AutoMirrored.Rounded.Send,
                label = stringResource(Res.string.talk_send),
                highlighted = false,
                enabled = draft.isNotBlank() || hasPhoto,
                onClick = onSend,
            )
        }
    }
}

/** Adds a photo for the next question: Bageecha's camera opens, with "Pick from gallery" in it. */
@Composable
private fun AddPhotoButton(onClick: () -> Unit) {
    val label = stringResource(Res.string.talk_add_photo)
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).semantics { contentDescription = label },
    ) {
        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, tint = Leaf)
    }
}

@Composable
private fun QuestionField(
    draft: String,
    onDraftChanged: (String) -> Unit,
    onSend: () -> Unit,
) {
    val hint = stringResource(Res.string.talk_ask_hint)
    BasicTextField(
        value = draft,
        onValueChange = onDraftChanged,
        modifier = Modifier.fillMaxWidth(),
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
        cursorBrush = SolidColor(Leaf),
        maxLines = 4,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Send,
        ),
        keyboardActions = KeyboardActions(onSend = { onSend() }),
        decorationBox = { field ->
            Box {
                if (draft.isEmpty()) {
                    Text(hint, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                }
                field()
            }
        },
    )
}

@Composable
private fun RoundButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
        if (highlighted && motionEnabled()) {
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
            enabled = enabled,
            shape = CircleShape,
            color = if (highlighted) Lime else ForestFill.copy(alpha = if (enabled) 1f else 0.4f),
            modifier = Modifier.size(56.dp).semantics { contentDescription = label },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = if (highlighted) OnLime else Color.White)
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
    val level = if (motionEnabled()) time else 0.5f
    Row(
        modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(BARS) { index ->
            val height = ((index * 37 % 10) / 10f) * level + 0.2f
            Box(Modifier.width(3.dp).height((18 * height.coerceIn(0.2f, 1f)).dp).background(Leaf, CircleShape))
        }
    }
}

private const val BARS = 22
