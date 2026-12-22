package com.bageecha.ui.photo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.bageecha.resources.Res
import com.bageecha.resources.camera_access_body
import com.bageecha.resources.camera_access_settings
import com.bageecha.resources.camera_access_title
import com.bageecha.resources.camera_allow
import com.bageecha.resources.camera_open_settings
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/**
 * Why the camera can't show, with the one thing that helps: the phone's own prompt while it can
 * still be shown ([canAsk]), else the app's page in Settings.
 */
@Composable
internal fun AccessMessage(canAsk: Boolean, onAllow: () -> Unit, onOpenSettings: () -> Unit) {
    CameraMessage(
        title = stringResource(Res.string.camera_access_title),
        body = stringResource(if (canAsk) Res.string.camera_access_body else Res.string.camera_access_settings),
        action = stringResource(if (canAsk) Res.string.camera_allow else Res.string.camera_open_settings),
        onAction = if (canAsk) onAllow else onOpenSettings,
    )
}

/** A card in the middle of the dark camera screen, with an optional [title] and button. */
@Composable
internal fun CameraMessage(
    body: String,
    title: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(Shapes.Card)
            .background(Card)
            .padding(Dimens.Gap20)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        if (title != null) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Forest)
        }
        Text(body, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
        if (action != null) {
            PrimaryButton(onClick = onAction, modifier = Modifier.fillMaxWidth()) {
                Text(action)
            }
        }
    }
}
