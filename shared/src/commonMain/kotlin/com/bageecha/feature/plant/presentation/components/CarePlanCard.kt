@file:Suppress("MagicNumber")

package com.bageecha.feature.plant.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.Diagnosis
import com.bageecha.resources.Res
import com.bageecha.resources.ai_on_phone
import com.bageecha.resources.plant_ai_note
import com.bageecha.resources.plant_steps_done
import com.bageecha.resources.scan_needs_care
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.AiBadge
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.motion.bouncySpring
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.CareBorder
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** What the last AI check found and the steps to fix it, ticked off as they are done. */
@Composable
fun CarePlanCard(
    diagnosis: Diagnosis,
    doneSteps: Set<Int>,
    onToggleStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier.fillMaxWidth().border(1.dp, CareBorder.copy(alpha = 0.6f), Shapes.Card), color = Card) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(Res.string.scan_needs_care),
                style = MaterialTheme.typography.labelSmall,
                color = CareInk,
                modifier = Modifier.background(CareWash, Shapes.Pill).padding(horizontal = 10.dp, vertical = 4.dp),
            )
            AiBadge(stringResource(Res.string.ai_on_phone))
            Box(Modifier.weight(1f))
            Text(
                stringResource(Res.string.plant_steps_done, doneSteps.size, diagnosis.steps.size),
                style = MaterialTheme.typography.labelSmall,
                color = InkSoft,
            )
        }
        Text(
            diagnosis.title,
            style = MaterialTheme.typography.titleLarge,
            color = Forest,
            modifier = Modifier.asHeading().padding(vertical = Dimens.Gap12),
        )
        diagnosis.steps.forEachIndexed { index, step ->
            StepRow(text = step, done = index in doneSteps, onToggle = { onToggleStep(index) })
        }
        Text(
            stringResource(Res.string.plant_ai_note),
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            modifier = Modifier.padding(top = Dimens.Gap8),
        )
    }
}

@Composable
private fun StepRow(
    text: String,
    done: Boolean,
    onToggle: () -> Unit,
) {
    val box by animateColorAsState(if (done) Leaf else Card, label = "stepBox")
    val tick by animateFloatAsState(if (done) 1f else 0f, bouncySpring(), label = "stepTick")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = done, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(vertical = Dimens.Gap8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        Box(
            Modifier
                .size(30.dp)
                .background(box, Shapes.Small)
                .border(if (done) 0.dp else 2.dp, if (done) Color.Transparent else CareBorder, Shapes.Small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = Card,
                modifier = Modifier.size(18.dp).scale(tick),
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (done) InkMuted else Ink,
            textDecoration = if (done) TextDecoration.LineThrough else null,
        )
    }
}
