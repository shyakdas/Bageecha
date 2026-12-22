package com.bageecha.feature.settings.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bageecha.core.privacy.DataSharing
import com.bageecha.feature.settings.presentation.screen.RowDivider
import com.bageecha.resources.Res
import com.bageecha.resources.settings_crash_reports
import com.bageecha.resources.settings_crash_reports_hint
import com.bageecha.resources.settings_privacy
import com.bageecha.resources.settings_usage_data
import com.bageecha.resources.settings_usage_data_hint
import com.bageecha.ui.components.BageechaSwitch
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.switchRow
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import org.jetbrains.compose.resources.stringResource

/**
 * Settings > Privacy: whether Bageecha may send usage data (Analytics, Performance Monitoring) and
 * crash reports (Crashlytics). Both are on until switched off; neither ever carries plant names,
 * notes, photos or chats.
 */
@Composable
fun PrivacyCard(
    sharing: DataSharing,
    onUsageData: (Boolean) -> Unit,
    onCrashReports: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(
            stringResource(Res.string.settings_privacy),
            style = MaterialTheme.typography.titleMedium,
            color = Forest,
            modifier = Modifier.padding(start = Dimens.Gap4),
        )
        SoftCard(Modifier.fillMaxWidth(), contentPadding = Dimens.Gap4) {
            PrivacySwitchRow(
                label = stringResource(Res.string.settings_usage_data),
                hint = stringResource(Res.string.settings_usage_data_hint),
                checked = sharing.usageData,
                onCheckedChange = onUsageData,
            )
            RowDivider()
            PrivacySwitchRow(
                label = stringResource(Res.string.settings_crash_reports),
                hint = stringResource(Res.string.settings_crash_reports_hint),
                checked = sharing.crashReports,
                onCheckedChange = onCrashReports,
            )
        }
    }
}

@Composable
private fun PrivacySwitchRow(
    label: String,
    hint: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .switchRow(checked, onCheckedChange)
            .padding(horizontal = Dimens.Gap14, vertical = Dimens.Gap10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = Ink)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = InkSoft)
        }
        BageechaSwitch(checked = checked, onCheckedChange = null)
    }
}
