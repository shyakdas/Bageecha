@file:Suppress("MagicNumber")

package com.bageecha.feature.scan.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bageecha.feature.assistant.domain.HealthCheck
import com.bageecha.resources.Res
import com.bageecha.resources.ai_gemini_cloud
import com.bageecha.resources.scan_ask
import com.bageecha.resources.scan_looks_fine
import com.bageecha.resources.scan_needs_care
import com.bageecha.resources.scan_see_what_to_do
import com.bageecha.resources.scan_sure
import com.bageecha.resources.scan_what_to_do
import com.bageecha.ui.accessibility.announceChanges
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.AiBadge
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/**
 * What Gemini found: the problem, how sure it is and the steps to fix it. [onSeeWhatToDo] and
 * [onAsk] are null until the owner picks which of their plants this is; the buttons hide till then.
 */
@Composable
fun HealthResult(
    check: HealthCheck,
    subject: String,
    onSeeWhatToDo: (() -> Unit)?,
    onAsk: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.Gap12)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                subject,
                style = MaterialTheme.typography.labelMedium,
                color = InkSoft,
                modifier = Modifier.weight(1f),
            )
            val (label, background, ink) = if (check.needsCare) {
                Triple(Res.string.scan_needs_care, CareWash, CareInk)
            } else {
                Triple(Res.string.scan_looks_fine, LeafWash, Leaf)
            }
            Text(
                stringResource(label),
                style = MaterialTheme.typography.labelSmall,
                color = ink,
                modifier = Modifier.background(background, Shapes.Pill).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        AiBadge(stringResource(Res.string.ai_gemini_cloud))
        Text(
            check.title,
            style = MaterialTheme.typography.headlineSmall,
            color = Forest,
            // The answer arrives after a wait, so it is read out as soon as it shows.
            modifier = Modifier.asHeading().announceChanges(),
        )
        ConfidenceBar(check.confidencePercent)
        if (check.steps.isNotEmpty()) Steps(check.steps)
        if (onSeeWhatToDo != null && onAsk != null) {
            // One above the other, full width, so each label fits in every language and text size.
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap12)) {
                PrimaryButton(onClick = onSeeWhatToDo, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.scan_see_what_to_do), textAlign = TextAlign.Center)
                }
                SecondaryButton(onClick = onAsk, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.scan_ask), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun Steps(steps: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(
            stringResource(Res.string.scan_what_to_do),
            style = MaterialTheme.typography.titleSmall,
            color = Forest,
        )
        steps.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
                Box(Modifier.size(22.dp).background(LeafWash, CircleShape), contentAlignment = Alignment.Center) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = Leaf)
                }
                Text(step, style = MaterialTheme.typography.bodyMedium, color = Ink, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ConfidenceBar(percent: Int) {
    val animate = motionEnabled()
    var shown by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) { shown = true }
    val fraction by animateFloatAsState(
        targetValue = if (shown) percent / 100f else 0f,
        animationSpec = if (animate) tween(900, 300) else tween(0),
        label = "confidence",
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
        Box(Modifier.weight(1f).height(8.dp).background(LeafWash, Shapes.Pill)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(Leaf, Shapes.Pill))
        }
        Text(
            stringResource(Res.string.scan_sure, percent),
            style = MaterialTheme.typography.labelMedium,
            color = Forest,
        )
    }
}
