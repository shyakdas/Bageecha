package com.bageecha.feature.announcement.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.bageecha.feature.announcement.domain.Announcement
import com.bageecha.feature.announcement.domain.AnnouncementLevel
import com.bageecha.resources.Res
import com.bageecha.resources.announcement_dismiss
import com.bageecha.resources.announcement_learn_more
import com.bageecha.ui.components.BannerCard
import com.bageecha.ui.components.newsBannerColors
import com.bageecha.ui.components.warningBannerColors
import org.jetbrains.compose.resources.stringResource

/**
 * A message from the team (outages, news), set in Remote Config. A warning uses the warm care
 * colours. The close button hides that announcement for good.
 */
@Composable
fun AnnouncementBanner(
    announcement: Announcement,
    onShown: (Announcement) -> Unit,
    onLinkOpened: (Announcement) -> Unit,
    onDismiss: (Announcement) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val colors = if (announcement.level == AnnouncementLevel.Warning) warningBannerColors() else newsBannerColors()
    LaunchedEffect(announcement.id) { onShown(announcement) }
    BannerCard(
        message = announcement.message,
        colors = colors,
        modifier = modifier,
        onClose = { onDismiss(announcement) },
        closeLabel = stringResource(Res.string.announcement_dismiss),
    ) {
        announcement.link?.let { link ->
            TextButton(
                onClick = {
                    uriHandler.openUri(link.url)
                    onLinkOpened(announcement)
                },
            ) {
                Text(
                    text = link.label ?: stringResource(Res.string.announcement_learn_more),
                    color = colors.action,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
