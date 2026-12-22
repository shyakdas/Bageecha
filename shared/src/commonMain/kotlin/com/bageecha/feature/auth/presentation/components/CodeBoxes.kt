@file:Suppress("MagicNumber")

package com.bageecha.feature.auth.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.resources.Res
import com.bageecha.resources.code_box
import com.bageecha.ui.motion.bouncySpring
import com.bageecha.ui.theme.Danger
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Outline
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** Six digit boxes. The next box shows a blinking caret; all turn green once full, red for a wrong code. */
@Composable
fun CodeBoxes(
    code: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val full = code.length == AuthRepository.CODE_LENGTH
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(AuthRepository.CODE_LENGTH) { index ->
            val digit = code.getOrNull(index)
            val active = index == code.length
            val label = stringResource(Res.string.code_box, index + 1)
            val background by animateColorAsState(
                if (full &&
                    !isError
                ) {
                    LeafWash
                } else {
                    Color.White
                },
                label = "boxBackground",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .background(background, Shapes.Small)
                    .border(
                        width = if (isError || full || active) 2.dp else 1.dp,
                        color = when {
                            isError -> Danger
                            full || active -> Leaf
                            else -> Outline
                        },
                        shape = Shapes.Small,
                    )
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = digit,
                    transitionSpec = {
                        (fadeIn() + scaleIn(bouncySpring()) + slideInVertically { it / 3 }) togetherWith fadeOut()
                    },
                    label = "digit",
                ) { value ->
                    if (value != null) {
                        Text(value.toString(), style = MaterialTheme.typography.headlineSmall, color = Forest)
                    } else if (active) {
                        Caret()
                    }
                }
            }
        }
    }
}

@Composable
private fun Caret() {
    val alpha by rememberInfiniteTransition(label = "caret").animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "caretAlpha",
    )
    Box(Modifier.size(width = 2.dp, height = 26.dp).alpha(alpha).background(Leaf))
}
