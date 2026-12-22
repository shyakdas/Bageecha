package com.bageecha.feature.weather.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.bageecha.resources.Res
import com.bageecha.resources.weather_location_allow
import com.bageecha.resources.weather_location_body
import com.bageecha.resources.weather_location_not_now
import com.bageecha.resources.weather_location_settings
import com.bageecha.resources.weather_location_title
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import org.jetbrains.compose.resources.stringResource

/**
 * Says why Bageecha wants the phone's rough location before the phone's own prompt. When the phone
 * won't show its prompt any more ([phoneCanAsk] false), Allow opens Settings and the note says so.
 */
@Composable
fun LocationAskDialog(
    phoneCanAsk: Boolean,
    onAllow: () -> Unit,
    onNotNow: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onNotNow,
        containerColor = Card,
        title = { Text(stringResource(Res.string.weather_location_title), color = Forest) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
                Text(stringResource(Res.string.weather_location_body), color = InkSoft)
                if (!phoneCanAsk) Text(stringResource(Res.string.weather_location_settings), color = InkSoft)
            }
        },
        confirmButton = {
            TextButton(onClick = onAllow) {
                Text(stringResource(Res.string.weather_location_allow), color = Forest)
            }
        },
        dismissButton = {
            TextButton(onClick = onNotNow) {
                Text(stringResource(Res.string.weather_location_not_now), color = InkSoft)
            }
        },
    )
}
