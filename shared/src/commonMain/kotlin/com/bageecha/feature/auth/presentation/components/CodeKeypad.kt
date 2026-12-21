@file:Suppress("MagicNumber")

package com.bageecha.feature.auth.presentation.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bageecha.feature.auth.presentation.CodeKey
import com.bageecha.resources.Res
import com.bageecha.resources.code_delete
import com.bageecha.ui.motion.pressScale
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** The 3 x 4 number pad from the prototype. */
@Composable
fun CodeKeypad(
    onKey: (CodeKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = listOf("123", "456", "789", " 0<")
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
                row.forEach { symbol ->
                    val keyModifier = Modifier.weight(1f).height(56.dp)
                    when (symbol) {
                        ' ' -> Box(keyModifier)

                        '<' -> KeypadKey(onClick = { onKey(CodeKey.Delete) }, modifier = keyModifier) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = stringResource(Res.string.code_delete),
                                tint = Forest,
                            )
                        }

                        else -> KeypadKey(onClick = { onKey(CodeKey.Digit(symbol)) }, modifier = keyModifier) {
                            Text(symbol.toString(), style = MaterialTheme.typography.headlineSmall, color = Forest)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = modifier.pressScale(interaction),
        shape = Shapes.Small,
        color = Color.White,
        shadowElevation = 1.dp,
        interactionSource = interaction,
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
