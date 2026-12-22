package com.bageecha.feature.announcement.domain

import com.bageecha.core.config.FeatureFlags
import com.bageecha.core.config.RemoteText

/**
 * The announcement Remote Config currently holds, or null when there is none. A link is kept only
 * when it is https, so a typo in the console can't open something unexpected.
 */
class ReadAnnouncementUseCase(private val featureFlags: FeatureFlags) {
    operator fun invoke(): Announcement? {
        val id = featureFlags.text(RemoteText.AnnouncementId).trim()
        val message = featureFlags.text(RemoteText.AnnouncementMessage).trim()
        if (id.isEmpty() || message.isEmpty()) return null
        val warning = featureFlags.text(RemoteText.AnnouncementLevel).trim().equals(WARNING_LEVEL, ignoreCase = true)
        return Announcement(
            id = id,
            message = message,
            level = if (warning) AnnouncementLevel.Warning else AnnouncementLevel.Info,
            link = readLink(),
        )
    }

    private fun readLink(): AnnouncementLink? {
        val url = featureFlags.text(RemoteText.AnnouncementLinkUrl).trim()
        val isHttps = url.startsWith(HTTPS_PREFIX, ignoreCase = true) && url.length > HTTPS_PREFIX.length
        if (!isHttps) return null
        val label = featureFlags.text(RemoteText.AnnouncementLinkLabel).trim().ifEmpty { null }
        return AnnouncementLink(url = url, label = label)
    }

    private companion object {
        const val WARNING_LEVEL = "warning"
        const val HTTPS_PREFIX = "https://"
    }
}
