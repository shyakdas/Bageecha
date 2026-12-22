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
import com.bageecha.feature.settings.presentation.SettingsUiState
import com.bageecha.feature.settings.presentation.components.LanguageSheet
import com.bageecha.feature.settings.presentation.components.PrivacyCard
import com.bageecha.feature.settings.presentation.components.ProfileCard
import com.bageecha.feature.settings.presentation.components.TextSizeCard
import com.bageecha.feature.settings.presentation.components.ThemeSheet
import com.bageecha.feature.settings.presentation.components.label
import com.bageecha.resources.Res
import com.bageecha.resources.settings_ai_helper
import com.bageecha.resources.settings_ai_helper_value
import com.bageecha.resources.settings_language
import com.bageecha.resources.settings_notifications
import com.bageecha.resources.settings_plus
import com.bageecha.resources.settings_plus_free
import com.bageecha.resources.settings_plus_on
import com.bageecha.resources.settings_show_tips
import com.bageecha.resources.settings_show_tips_value
import com.bageecha.resources.settings_theme
import com.bageecha.resources.settings_title
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.BageechaSwitch
import com.bageecha.ui.components.NotificationsOffNote
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.components.switchRow
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.Line
import com.bageecha.ui.theme.MintInk
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** Profile, Plus, text size, language, theme, AI, notifications and privacy. Sign out lives in Profile. */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    // The phone has Bageecha's notifications off; shown under the switch while it is on.
    notificationsBlocked: Boolean = false,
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
        Text(
            stringResource(Res.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Forest,
            modifier = Modifier.asHeading(),
        )
        ProfileCard(state, Modifier.riseIn(0), onClick = actions.onOpenProfile)
        PlusBanner(state.isPlus, actions.onOpenPlus, Modifier.riseIn(1))
        TextSizeCard(state.settings.textSize, actions.onTextSize, Modifier.riseIn(2))
        SettingsRows(state, actions, notificationsBlocked, Modifier.riseIn(3))
        PrivacyCard(state.dataSharing, actions.onUsageData, actions.onCrashReports, Modifier.riseIn(4))
    }
    if (state.showLanguageSheet) {
        LanguageSheet(state.settings.language, actions.onLanguagePicked, actions.onCloseSheet)
    }
    if (state.showThemeSheet) {
        ThemeSheet(state.settings.themeMode, actions.onThemePicked, actions.onCloseSheet)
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
    notificationsBlocked: Boolean,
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
            Modifier
                .fillMaxWidth()
                .switchRow(state.settings.notificationsOn, actions.onNotifications)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.settings_notifications),
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                modifier = Modifier.weight(1f),
            )
            BageechaSwitch(checked = state.settings.notificationsOn, onCheckedChange = null)
        }
        if (state.settings.notificationsOn && notificationsBlocked) {
            NotificationsOffNote(
                onTurnOn = actions.onTurnOnPhoneNotifications,
                modifier = Modifier.padding(start = 14.dp, end = 4.dp, bottom = 6.dp),
            )
        }
        RowDivider()
        SettingRow(
            stringResource(Res.string.settings_show_tips),
            stringResource(Res.string.settings_show_tips_value),
            Leaf,
            actions.onShowTips,
        )
    }
}

@Composable
internal fun SettingRow(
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
internal fun RowDivider() = HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = Line)
