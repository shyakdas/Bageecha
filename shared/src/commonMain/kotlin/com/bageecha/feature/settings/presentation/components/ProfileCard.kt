@file:Suppress("MagicNumber")

package com.bageecha.feature.settings.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.auth.domain.SignInMethod
import com.bageecha.feature.settings.presentation.SettingsUiState
import com.bageecha.resources.Res
import com.bageecha.resources.method_google
import com.bageecha.resources.method_phone
import com.bageecha.resources.profile_open
import com.bageecha.resources.settings_plan_free
import com.bageecha.resources.settings_plan_plus
import com.bageecha.resources.settings_signed_in_with
import com.bageecha.resources.settings_your_garden
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** The owner's name, how they signed in and their plan. With [onClick] it opens Profile. */
@Composable
fun ProfileCard(
    state: SettingsUiState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val owner = state.owner
    val openLabel = stringResource(Res.string.profile_open)
    val clickModifier = if (onClick != null) {
        Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = openLabel }
    } else {
        Modifier
    }
    SoftCard(modifier.fillMaxWidth().then(clickModifier)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
        ) {
            Box(Modifier.size(52.dp).background(Lime, CircleShape), contentAlignment = Alignment.Center) {
                Text(
                    owner?.name?.take(1)?.uppercase().orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    color = OnLime,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    owner?.name ?: stringResource(Res.string.settings_your_garden),
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                )
                val method = when (owner?.method) {
                    SignInMethod.Google -> stringResource(Res.string.method_google)
                    else -> stringResource(Res.string.method_phone)
                }
                Text(
                    stringResource(Res.string.settings_signed_in_with, method, state.plantCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft,
                )
                PlanTag(state.isPlus, Modifier.padding(top = 6.dp))
            }
            if (onClick != null) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Leaf)
            }
        }
    }
}

/** "Free plan" or "Plus member", so nobody on the free plan reads the Plus card as theirs. */
@Composable
private fun PlanTag(
    isPlus: Boolean,
    modifier: Modifier = Modifier,
) {
    Text(
        stringResource(if (isPlus) Res.string.settings_plan_plus else Res.string.settings_plan_free),
        style = MaterialTheme.typography.labelSmall,
        color = if (isPlus) OnLime else Forest,
        modifier = modifier
            .background(if (isPlus) Lime else LeafWash, Shapes.Pill)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}
