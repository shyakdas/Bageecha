@file:Suppress("MagicNumber")

package com.bageecha.feature.settings.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bageecha.feature.auth.domain.SignInMethod
import com.bageecha.feature.settings.presentation.SettingsUiState
import com.bageecha.feature.settings.presentation.components.LanguageSheet
import com.bageecha.feature.settings.presentation.components.TextSizeCard
import com.bageecha.feature.settings.presentation.components.ThemeSheet
import com.bageecha.feature.settings.presentation.components.label
import com.bageecha.resources.Res
import com.bageecha.resources.method_google
import com.bageecha.resources.method_phone
import com.bageecha.resources.settings_ai_helper
import com.bageecha.resources.settings_ai_helper_value
import com.bageecha.resources.settings_language
import com.bageecha.resources.settings_notifications
import com.bageecha.resources.settings_plan_free
import com.bageecha.resources.settings_plan_plus
import com.bageecha.resources.settings_plus
import com.bageecha.resources.settings_plus_free
import com.bageecha.resources.settings_plus_on
import com.bageecha.resources.settings_sign_out
import com.bageecha.resources.settings_signed_in_with
import com.bageecha.resources.settings_theme
import com.bageecha.resources.settings_title
import com.bageecha.resources.settings_your_garden
import com.bageecha.ui.components.BageechaSwitch
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Danger
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.Line
import com.bageecha.ui.theme.MintInk
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** Account, Plus, text size, language, AI and notifications. */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = Dimens.Gap12,
                bottom =
                Dimens.BottomBarClearance + 16.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap14),
    ) {
        Text(stringResource(Res.string.settings_title), style = MaterialTheme.typography.headlineMedium, color = Forest)
        ProfileCard(state, Modifier.riseIn(0))
        PlusBanner(state.isPlus, actions.onOpenPlus, Modifier.riseIn(1))
        TextSizeCard(state.settings.textSize, actions.onTextSize, Modifier.riseIn(2))
        SettingsRows(state, actions, Modifier.riseIn(3))
        SecondaryButton(
            onClick = actions.onSignOut,
            contentColor = Danger,
            modifier = Modifier.fillMaxWidth().riseIn(4),
        ) {
            Text(stringResource(Res.string.settings_sign_out))
        }
    }
    if (state.showLanguageSheet) {
        LanguageSheet(state.settings.language, actions.onLanguagePicked, actions.onCloseSheet)
    }
    if (state.showThemeSheet) {
        ThemeSheet(state.settings.themeMode, actions.onThemePicked, actions.onCloseSheet)
    }
}

@Composable
private fun ProfileCard(
    state: SettingsUiState,
    modifier: Modifier = Modifier,
) {
    val owner = state.owner
    SoftCard(modifier.fillMaxWidth()) {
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
            Column {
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
        }
    }
}

@Composable
private fun PlusBanner(
    isPlus: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = Shapes.Card,
        color = ForestFill,
        modifier = modifier.fillMaxWidth().softShadow(Shapes.Card),
    ) {
        Row(
            Modifier.padding(Dimens.Gap16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
        ) {
            Box(Modifier.size(44.dp).background(Lime, Shapes.Small), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = OnLime)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.settings_plus),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Text(
                    stringResource(if (isPlus) Res.string.settings_plus_on else Res.string.settings_plus_free),
                    style = MaterialTheme.typography.bodySmall,
                    color = MintInk,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Lime)
        }
    }
}

@Composable
private fun SettingsRows(
    state: SettingsUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier.fillMaxWidth(), contentPadding = 4.dp) {
        SettingRow(
            stringResource(Res.string.settings_language),
            state.settings.language.nativeName,
            Leaf,
            actions.onOpenLanguages,
        )
        RowDivider()
        SettingRow(
            stringResource(Res.string.settings_theme),
            stringResource(state.settings.themeMode.label),
            Leaf,
            actions.onOpenThemes,
        )
        RowDivider()
        SettingRow(
            stringResource(Res.string.settings_ai_helper),
            stringResource(Res.string.settings_ai_helper_value),
            InkSoft,
        )
        RowDivider()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.settings_notifications),
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                modifier = Modifier.weight(1f),
            )
            BageechaSwitch(checked = state.settings.notificationsOn, onCheckedChange = actions.onNotifications)
        }
    }
}

@Composable
private fun SettingRow(
    label: String,
    value: String,
    valueColor: Color,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = Ink, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelMedium, color = valueColor)
        if (onClick != null) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = valueColor)
        }
    }
}

@Composable
private fun RowDivider() = HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = Line)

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
