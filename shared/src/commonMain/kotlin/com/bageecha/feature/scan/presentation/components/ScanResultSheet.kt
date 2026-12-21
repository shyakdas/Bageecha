@file:Suppress("MagicNumber")

package com.bageecha.feature.scan.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bageecha.feature.assistant.domain.ScanResult
import com.bageecha.resources.Res
import com.bageecha.resources.ai_result_on_phone
import com.bageecha.resources.scan_ask
import com.bageecha.resources.scan_looks_fine
import com.bageecha.resources.scan_needs_care
import com.bageecha.resources.scan_second_opinion
import com.bageecha.resources.scan_see_what_to_do
import com.bageecha.resources.scan_sure
import com.bageecha.ui.components.AiBadge
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Line
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** The white sheet that slides up with what the check found. */
@Composable
fun ScanResultSheet(
    result: ScanResult,
    onSeeWhatToDo: () -> Unit,
    onAsk: () -> Unit,
    onOpenPlus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White, Shapes.Sheet)
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(5.dp).background(Line, Shapes.Pill))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                result.subject,
                style = MaterialTheme.typography.labelMedium,
                color = InkSoft,
                modifier = Modifier.weight(1f),
            )
            val (label, background, ink) = if (result.needsCare) {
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
        AiBadge(stringResource(Res.string.ai_result_on_phone))
        Text(result.title, style = MaterialTheme.typography.headlineSmall, color = Forest)
        ConfidenceBar(result.confidencePercent)
        Text(
            text = stringResource(Res.string.scan_second_opinion),
            style = MaterialTheme.typography.bodySmall,
            color = Leaf,
            modifier = Modifier.clickable(role = Role.Button, onClick = onOpenPlus).padding(vertical = 4.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12)) {
            PrimaryButton(onClick = onSeeWhatToDo, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.scan_see_what_to_do), maxLines = 1)
            }
            SecondaryButton(onClick = onAsk, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.scan_ask), maxLines = 1)
            }
        }
    }
}

@Composable
private fun ConfidenceBar(percent: Int) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fraction by animateFloatAsState(if (shown) percent / 100f else 0f, tween(900, 300), label = "confidence")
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
