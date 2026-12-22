package com.bageecha.feature.appupdate.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.bageecha.feature.appupdate.domain.SoftUpdateState
import com.bageecha.resources.Res
import com.bageecha.resources.soft_update_available
import com.bageecha.resources.soft_update_downloaded
import com.bageecha.resources.soft_update_later
import com.bageecha.resources.soft_update_restart
import com.bageecha.resources.soft_update_update
import com.bageecha.ui.components.BannerCard
import com.bageecha.ui.components.newsBannerColors
import org.jetbrains.compose.resources.stringResource

/**
 * Offers a newer version ([SoftUpdateState.Available]) or, on Android once Play has downloaded it, a
 * restart to install it ([SoftUpdateState.ReadyToInstall]). It never blocks the app: "Later" hides it
 * until the next launch. Shows nothing for [SoftUpdateState.None].
 */
@Composable
fun SoftUpdateBanner(
    state: SoftUpdateState,
    onShown: () -> Unit,
    onUpdate: () -> Unit,
    onRestart: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == SoftUpdateState.None) return
    val uriHandler = LocalUriHandler.current
    val readyToInstall = state == SoftUpdateState.ReadyToInstall
    val colors = newsBannerColors()
    val message = if (readyToInstall) Res.string.soft_update_downloaded else Res.string.soft_update_available
    val action = if (readyToInstall) Res.string.soft_update_restart else Res.string.soft_update_update
    LaunchedEffect(Unit) { onShown() }
    BannerCard(
        message = stringResource(message),
        colors = colors,
        modifier = modifier,
    ) {
        TextButton(onClick = onLater) {
            Text(stringResource(Res.string.soft_update_later), color = colors.content)
        }
        TextButton(
            onClick = {
                if (readyToInstall) {
                    onRestart()
                } else {
                    (state as? SoftUpdateState.Available)?.storeUrl?.let(uriHandler::openUri)
                    onUpdate()
                }
            },
        ) {
            Text(
                text = stringResource(action),
                color = colors.action,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
