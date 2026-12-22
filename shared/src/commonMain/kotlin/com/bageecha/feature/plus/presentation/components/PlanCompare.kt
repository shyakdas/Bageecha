@file:Suppress("MagicNumber")

package com.bageecha.feature.plus.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bageecha.feature.plus.domain.BillingPeriod
import com.bageecha.feature.plus.domain.PlusPrices
import com.bageecha.resources.Res
import com.bageecha.resources.ai_cloud
import com.bageecha.resources.ai_phone
import com.bageecha.resources.plus_feature_1
import com.bageecha.resources.plus_feature_2
import com.bageecha.resources.plus_feature_3
import com.bageecha.resources.plus_free
import com.bageecha.resources.plus_free_1
import com.bageecha.resources.plus_free_2
import com.bageecha.resources.plus_free_3
import com.bageecha.resources.plus_free_price
import com.bageecha.resources.plus_name
import com.bageecha.resources.plus_per_month
import com.bageecha.resources.plus_per_year
import com.bageecha.resources.plus_price
import com.bageecha.resources.plus_your_plan
import com.bageecha.ui.components.AiBadge
import com.bageecha.ui.components.AiBadgeTone
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.MintInk
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Free and Plus side by side; the Plus price follows the billing toggle. */
@Composable
fun PlanCompare(
    period: BillingPeriod,
    isPlus: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
        PlanColumn(
            name = stringResource(Res.string.plus_free),
            badge = { AiBadge(stringResource(Res.string.ai_phone)) },
            price = {
                Text(
                    stringResource(Res.string.plus_free_price),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Ink,
                )
            },
            features = listOf(Res.string.plus_free_1, Res.string.plus_free_2, Res.string.plus_free_3),
            background = Card,
            ink = Ink,
            sub = InkSoft,
            tick = Leaf,
            isCurrent = !isPlus,
            modifier = Modifier.weight(1f),
        )
        PlanColumn(
            name = stringResource(Res.string.plus_name),
            badge = { AiBadge(stringResource(Res.string.ai_cloud), tone = AiBadgeTone.Dark) },
            price = { PlusPrice(period) },
            features = listOf(Res.string.plus_feature_1, Res.string.plus_feature_2, Res.string.plus_feature_3),
            background = ForestFill,
            ink = Color.White,
            sub = MintInk,
            tick = Lime,
            isCurrent = isPlus,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PlusPrice(period: BillingPeriod) {
    AnimatedContent(
        targetState = period,
        transitionSpec = {
            (slideInVertically { it / 2 } + fadeIn()) togetherWith
                (slideOutVertically { -it / 2 } + fadeOut())
        },
        label = "price",
    ) { billing ->
        val (amount, per) = when (billing) {
            BillingPeriod.Yearly -> PlusPrices.YEARLY_RUPEES to Res.string.plus_per_year
            BillingPeriod.Monthly -> PlusPrices.MONTHLY_RUPEES to Res.string.plus_per_month
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(Res.string.plus_price, amount),
                style = MaterialTheme.typography.headlineSmall,
                color = Lime,
            )
            Text(
                stringResource(per),
                style = MaterialTheme.typography.bodySmall,
                color = MintInk,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
    }
}

@Suppress("LongParameterList") // Both columns share this layout and differ only in content and colour.
@Composable
private fun PlanColumn(
    name: String,
    badge: @Composable () -> Unit,
    price: @Composable () -> Unit,
    features: List<StringResource>,
    background: Color,
    ink: Color,
    sub: Color,
    tick: Color,
    isCurrent: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxHeight().softShadow(Shapes.Card).background(background, Shapes.Card).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap8),
    ) {
        Text(name, style = MaterialTheme.typography.titleMedium, color = ink)
        if (isCurrent) YourPlanTag(ink = ink)
        badge()
        price()
        features.forEach { feature ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = tick,
                    modifier = Modifier.size(Dimens.IconSmall).padding(top = 2.dp),
                )
                Text(stringResource(feature), style = MaterialTheme.typography.bodySmall, color = sub)
            }
        }
    }
}

/** "Your plan", on the column for the plan this person has now. */
@Composable
private fun YourPlanTag(ink: Color) {
    Text(
        stringResource(Res.string.plus_your_plan),
        style = MaterialTheme.typography.labelSmall,
        color = ink,
        modifier = Modifier.border(1.dp, ink, Shapes.Pill).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
