package com.bageecha.feature.reminders.data

import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.domain.ReminderNotice
import com.bageecha.feature.reminders.domain.ReminderTexts
import com.bageecha.feature.reminders.domain.ReminderType
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.resources.Res
import com.bageecha.resources.reminder_notice_channel
import com.bageecha.resources.reminder_notice_channel_about
import com.bageecha.resources.reminder_notice_check_bed
import com.bageecha.resources.reminder_notice_check_body
import com.bageecha.resources.reminder_notice_check_garden
import com.bageecha.resources.reminder_notice_feed_bed
import com.bageecha.resources.reminder_notice_feed_body
import com.bageecha.resources.reminder_notice_feed_garden
import com.bageecha.resources.reminder_notice_mist_bed
import com.bageecha.resources.reminder_notice_mist_body
import com.bageecha.resources.reminder_notice_mist_garden
import com.bageecha.resources.reminder_notice_water_bed
import com.bageecha.resources.reminder_notice_water_body
import com.bageecha.resources.reminder_notice_water_garden
import com.bageecha.ui.locale.useResourceLanguage
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/**
 * Which strings a reminder's notification uses: "Time to water your Terrace pots" for a bed, "Time
 * to water your garden" for the whole garden, and a short tip for the kind of care.
 */
internal data class ReminderWording(
    val title: StringResource,
    /** The bed's name for the title, or null when the title takes none. */
    val bedName: String?,
    val body: StringResource,
)

internal fun Reminder.wording(): ReminderWording {
    val bed = bedName?.trim()?.ifEmpty { null }
    val titles = when (type) {
        ReminderType.Water -> Res.string.reminder_notice_water_bed to Res.string.reminder_notice_water_garden
        ReminderType.Feed -> Res.string.reminder_notice_feed_bed to Res.string.reminder_notice_feed_garden
        ReminderType.Mist -> Res.string.reminder_notice_mist_bed to Res.string.reminder_notice_mist_garden
        ReminderType.Check -> Res.string.reminder_notice_check_bed to Res.string.reminder_notice_check_garden
    }
    val body = when (type) {
        ReminderType.Water -> Res.string.reminder_notice_water_body
        ReminderType.Feed -> Res.string.reminder_notice_feed_body
        ReminderType.Mist -> Res.string.reminder_notice_mist_body
        ReminderType.Check -> Res.string.reminder_notice_check_body
    }
    return ReminderWording(title = if (bed != null) titles.first else titles.second, bedName = bed, body = body)
}

/**
 * Notification text from the app's string resources, in the language picked in Settings (not the
 * phone's), so it can be worked out without a screen and handed to the phone ahead of time.
 */
class ResourceReminderTexts : ReminderTexts {
    override suspend fun notice(reminder: Reminder, language: AppLanguage): ReminderNotice {
        useResourceLanguage(language.tag)
        val wording = reminder.wording()
        val title = wording.bedName?.let { getString(wording.title, it) } ?: getString(wording.title)
        return ReminderNotice(title = title, body = getString(wording.body))
    }

    override suspend fun channel(language: AppLanguage): ReminderNotice {
        useResourceLanguage(language.tag)
        return ReminderNotice(
            title = getString(Res.string.reminder_notice_channel),
            body = getString(Res.string.reminder_notice_channel_about),
        )
    }
}
