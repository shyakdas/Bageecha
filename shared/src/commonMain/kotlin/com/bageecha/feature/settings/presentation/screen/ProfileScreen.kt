@file:Suppress("MagicNumber")

package com.bageecha.feature.settings.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.bageecha.feature.settings.presentation.SettingsUiState
import com.bageecha.feature.settings.presentation.components.PrivacyCard
import com.bageecha.feature.settings.presentation.components.ProfileCard
import com.bageecha.resources.Res
import com.bageecha.resources.profile_privacy
import com.bageecha.resources.profile_title
import com.bageecha.resources.profile_version
import com.bageecha.resources.settings_sign_out
import com.bageecha.ui.about.PRIVACY_POLICY_URL
import com.bageecha.ui.about.rememberAppVersion
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Danger
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Paper
import org.jetbrains.compose.resources.stringResource

/** The owner's account page, reached from the card at the top of Settings. */
@Composable
fun ProfileScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    onUsageData: (Boolean) -> Unit = {},
    onCrashReports: (Boolean) -> Unit = {},
    appVersion: String = rememberAppVersion(),
) {
    val uriHandler = LocalUriHandler.current
    Column(
        Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.Gap12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap14),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
        ) {
            BackButton(onClick = onBack)
            Text(
                stringResource(Res.string.profile_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Forest,
                modifier = Modifier.asHeading(),
            )
        }
        ProfileCard(state, Modifier.riseIn(0))
        SoftCard(Modifier.fillMaxWidth().riseIn(1), contentPadding = Dimens.Gap4) {
            SettingRow(
                stringResource(Res.string.profile_privacy),
                "",
                Leaf,
                onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) },
            )
            RowDivider()
            SettingRow(stringResource(Res.string.profile_version), appVersion, InkSoft)
        }
        PrivacyCard(state.dataSharing, onUsageData, onCrashReports, Modifier.riseIn(2))
        SecondaryButton(
            onClick = onSignOut,
            contentColor = Danger,
            modifier = Modifier.fillMaxWidth().riseIn(3),
        ) {
            Text(stringResource(Res.string.settings_sign_out))
        }
    }
}
