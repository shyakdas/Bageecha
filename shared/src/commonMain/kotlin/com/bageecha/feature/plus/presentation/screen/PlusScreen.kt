@file:Suppress("MagicNumber")

package com.bageecha.feature.plus.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bageecha.feature.plus.domain.BillingPeriod
import com.bageecha.feature.plus.domain.PlusPrices
import com.bageecha.feature.plus.presentation.PlusUiState
import com.bageecha.feature.plus.presentation.components.PlanCompare
import com.bageecha.resources.Res
import com.bageecha.resources.plus_advanced
import com.bageecha.resources.plus_advanced_body
import com.bageecha.resources.plus_body
import com.bageecha.resources.plus_demo_note
import com.bageecha.resources.plus_fair_use
import com.bageecha.resources.plus_free_left
import com.bageecha.resources.plus_kicker
import com.bageecha.resources.plus_legal
import com.bageecha.resources.plus_monthly
import com.bageecha.resources.plus_monthly_note
import com.bageecha.resources.plus_on
import com.bageecha.resources.plus_start_monthly
import com.bageecha.resources.plus_start_yearly
import com.bageecha.resources.plus_this_month
import com.bageecha.resources.plus_title
import com.bageecha.resources.plus_usage
import com.bageecha.resources.plus_yearly
import com.bageecha.resources.plus_yearly_note
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SegmentedTabs
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.ForestRaised
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.MintInk
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** Bageecha Plus: what it adds over the free phone AI, the price and the fair-use limit. */
@Composable
fun PlusScreen(
    state: PlusUiState,
    onBack: () -> Unit,
    onPeriodSelected: (BillingPeriod) -> Unit,
    onToggleAdvanced: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Paper).verticalScroll(rememberScrollState())) {
        PlusHeader(state, onBack)
        Column(
            Modifier.navigationBarsPadding().padding(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        ) {
            PlanCompare(state.period, Modifier.riseIn(0))
            SegmentedTabs(
                labels = listOf(
                    "${stringResource(
                        Res.string.plus_monthly,
                    )} · ${stringResource(Res.string.plus_monthly_note, PlusPrices.MONTHLY_RUPEES)}",
                    "${stringResource(
                        Res.string.plus_yearly,
                    )} · ${stringResource(Res.string.plus_yearly_note, PlusPrices.YEARLY_SAVING_PERCENT)}",
                ),
                selectedIndex = BillingPeriod.entries.indexOf(state.period),
                onSelect = { onPeriodSelected(BillingPeriod.entries[it]) },
                modifier = Modifier.riseIn(1),
            )
            UsageCard(state, Modifier.riseIn(2))
            AdvancedCard(state.showAdvanced, onToggleAdvanced, Modifier.riseIn(3))
            StartArea(state)
            Text(
                stringResource(Res.string.plus_legal),
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PlusHeader(
    state: PlusUiState,
    onBack: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(ForestRaised, Forest)), HeaderShape)
            .clip(HeaderShape),
    ) {
        GlowOrb(Modifier.align(Alignment.TopEnd).offset(x = 40.dp, y = (-20).dp))
        Column(
            Modifier.statusBarsPadding().padding(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap10),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = onBack, containerColor = Color.White.copy(alpha = 0.9f))
                Box(Modifier.weight(1f))
                val badge = if (state.status.isSubscribed) {
                    stringResource(Res.string.plus_on)
                } else {
                    stringResource(Res.string.plus_free_left, state.status.freeChecksLeft)
                }
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Forest,
                    modifier = Modifier.background(Lime, Shapes.Pill).padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            Text(stringResource(Res.string.plus_kicker), style = MaterialTheme.typography.labelMedium, color = Lime)
            Text(
                stringResource(Res.string.plus_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
            Text(stringResource(Res.string.plus_body), style = MaterialTheme.typography.bodyMedium, color = MintInk)
        }
    }
}

@Composable
private fun GlowOrb(modifier: Modifier = Modifier) {
    val scale = if (motionEnabled()) {
        rememberInfiniteTransition(label = "orb").animateFloat(
            initialValue = 0.9f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(tween(2_600), RepeatMode.Reverse),
            label = "orbScale",
        ).value
    } else {
        1f
    }
    Box(
        modifier
            .size(180.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(Brush.radialGradient(listOf(Lime.copy(alpha = 0.35f), Color.Transparent)), CircleShape),
    )
}

@Composable
private fun UsageCard(
    state: PlusUiState,
    modifier: Modifier = Modifier,
) {
    val status = state.status
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val used = (status.checksUsed.toFloat() / status.checkLimit).coerceIn(MIN_BAR, 1f)
    val fraction by animateFloatAsState(if (shown) used else 0f, tween(1_100, 500), label = "usage")
    SoftCard(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.plus_this_month),
                style = MaterialTheme.typography.titleMedium,
                color = Forest,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(Res.string.plus_usage, status.checksUsed, status.checkLimit),
                style = MaterialTheme.typography.labelMedium,
                color = Leaf,
            )
        }
        Box(Modifier.fillMaxWidth().height(10.dp).background(LeafWash, Shapes.Pill)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(Leaf, Shapes.Pill))
        }
        Text(
            stringResource(Res.string.plus_fair_use, status.checkLimit, status.voiceMinutesLimit),
            style = MaterialTheme.typography.bodySmall,
            color = InkSoft,
        )
    }
}

@Composable
private fun AdvancedCard(
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.plus_advanced),
                style = MaterialTheme.typography.titleSmall,
                color = Forest,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = Forest,
            )
        }
        AnimatedVisibility(visible = open, enter = expandVertically(), exit = shrinkVertically()) {
            Text(
                stringResource(Res.string.plus_advanced_body),
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft,
                modifier = Modifier.padding(top = Dimens.Gap8),
            )
        }
    }
}

@Composable
private fun StartArea(state: PlusUiState) {
    if (state.status.isSubscribed) {
        Row(
            Modifier.fillMaxWidth().background(LeafWash, Shapes.Button).padding(Dimens.Gap16),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Leaf)
            Text(
                stringResource(Res.string.plus_on),
                style = MaterialTheme.typography.titleMedium,
                color = Forest,
                modifier = Modifier.padding(start = Dimens.Gap8),
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
            // Google Play Billing is not wired in yet, so the button stays off until it is.
            PrimaryButton(onClick = {}, enabled = state.status.canBuy, modifier = Modifier.fillMaxWidth()) {
                val label = when (state.period) {
                    BillingPeriod.Yearly -> stringResource(Res.string.plus_start_yearly, PlusPrices.YEARLY_RUPEES)
                    BillingPeriod.Monthly -> stringResource(Res.string.plus_start_monthly, PlusPrices.MONTHLY_RUPEES)
                }
                Text(label)
            }
            Text(
                stringResource(Res.string.plus_demo_note),
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private const val MIN_BAR = 0.03f
private val HeaderShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
