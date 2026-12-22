@file:Suppress("MagicNumber")

package com.bageecha.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.ui.motion.pressScale
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.Outline
import com.bageecha.ui.theme.Shapes

/** A pill that can be picked from a row of options (language, bed, sunlight...), with an optional [leading] picture. */
@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accessibilityLabel: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val background by animateColorAsState(if (selected) ForestFill else Card, label = "chipBackground")
    val content by animateColorAsState(if (selected) Color.White else Forest, label = "chipContent")
    Surface(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = Dimens.MinTouch - 4.dp)
            .pressScale(interaction)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                if (accessibilityLabel != null) contentDescription = accessibilityLabel
            },
        shape = Shapes.Pill,
        color = background,
        contentColor = content,
        border = if (selected) null else BorderStroke(1.dp, Outline),
        interactionSource = interaction,
    ) {
        if (leading == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = Dimens.Gap16, vertical = 10.dp),
            ) {
                Text(text = text, style = MaterialTheme.typography.labelMedium, color = content)
            }
        } else {
            Row(
                modifier = Modifier.padding(start = 6.dp, end = Dimens.Gap16, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap8),
            ) {
                leading()
                Text(text = text, style = MaterialTheme.typography.labelMedium, color = content)
            }
        }
    }
}
