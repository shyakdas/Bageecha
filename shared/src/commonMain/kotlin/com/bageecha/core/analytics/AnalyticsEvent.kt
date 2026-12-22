package com.bageecha.core.analytics

/**
 * Every analytics event the app sends, so names and parameters stay fixed in one place. Names and
 * keys follow Firebase's rules and the naming scheme Picmorrow and MoneyTrack share: snake_case, object
 * then past-tense verb, at most 40 characters. Values are short fixed words (a care action, a plant
 * kind), never plant names, notes, photos, chat text or phone numbers.
 *
 * The first-run funnel, in order: screen_view `welcome`, [SignInStarted], [SignInCodeSent],
 * [SignInCompleted], screen_view `today`, [PlantAdded], [CareTaskDone]. Screen views come on top of
 * these from the app root (see [screenNameFor]). docs/analytics-events.md lists them all.
 */
sealed class AnalyticsEvent(val name: String, val params: Map<String, String> = emptyMap()) {
    // Welcome and sign-in

    data class WelcomeLanguagePicked(val language: String) :
        AnalyticsEvent("welcome_language_picked", mapOf("language" to language))

    data class SignInStarted(val method: SignInMethod) :
        AnalyticsEvent("sign_in_started", mapOf("method" to method.value))

    /** Firebase sent the text message with the code. */
    data object SignInCodeSent : AnalyticsEvent("sign_in_code_sent")

    data class SignInCompleted(val method: SignInMethod) :
        AnalyticsEvent("sign_in_completed", mapOf("method" to method.value))

    /** [reason] is `wrong_code`, `too_many_tries`, `not_set_up` or `other`. */
    data class SignInFailed(val method: SignInMethod, val reason: String) :
        AnalyticsEvent("sign_in_failed", mapOf("method" to method.value, "reason" to reason))

    data object SignedOut : AnalyticsEvent("signed_out")

    // Today

    /** A care tab (water, check, feed) was picked on Today. */
    data class CareTabSelected(val action: String) :
        AnalyticsEvent("care_tab_selected", mapOf("action" to action))

    data class CareTaskDone(val action: String) : AnalyticsEvent("care_task_done", mapOf("action" to action))

    data class CareTaskUndone(val action: String) : AnalyticsEvent("care_task_undone", mapOf("action" to action))

    // Plants and beds

    /** [aiFilled] says the form was filled from a photo the AI named. */
    data class PlantAdded(val kind: String, val aiFilled: Boolean, val feedSchedule: Boolean) :
        AnalyticsEvent(
            name = "plant_added",
            params = mapOf(
                "kind" to kind,
                "ai_filled" to aiFilled.toString(),
                "feed_schedule" to feedSchedule.toString(),
            ),
        )

    data object PlantAddFailed : AnalyticsEvent("plant_add_failed", mapOf("reason" to "save_failed"))

    data object PlantDeleted : AnalyticsEvent("plant_deleted")

    data object PlantDeleteFailed : AnalyticsEvent("plant_delete_failed", mapOf("reason" to "delete_failed"))

    data object BedRenamed : AnalyticsEvent("bed_renamed")

    data object BedDeleted : AnalyticsEvent("bed_deleted")

    // AI (Gemini through Firebase AI Logic)

    /** The AI looked at a photo on Add plant. [result] is `plant`, `not_plant` or `failed`. */
    data class PlantIdentified(val result: String) :
        AnalyticsEvent("plant_identified", mapOf("result" to result))

    /** A photo health check finished. [result] is `healthy`, `needs_care`, `not_plant` or `failed`. */
    data class HealthCheckFinished(val result: String, val plantPicked: Boolean) :
        AnalyticsEvent(
            name = "health_check_finished",
            params = mapOf("result" to result, "plant_picked" to plantPicked.toString()),
        )

    /** The gardener asked the plant helper something; [input] is `typed` or `voice`. */
    data class PlantQuestionAsked(val input: String) :
        AnalyticsEvent("plant_question_asked", mapOf("input" to input))

    /** The plant helper answered, or could not. [result] is `answered` or `failed`. */
    data class PlantChatAnswered(val result: String) :
        AnalyticsEvent("plant_chat_answered", mapOf("result" to result))

    // Reminders

    data class ReminderSaved(val type: String, val isNew: Boolean, val days: Int) :
        AnalyticsEvent(
            name = "reminder_saved",
            params = mapOf("type" to type, "is_new" to isNew.toString(), "days" to days.toString()),
        )

    data object ReminderDeleted : AnalyticsEvent("reminder_deleted")

    data class ReminderToggled(val enabled: Boolean) :
        AnalyticsEvent("reminder_toggled", mapOf("enabled" to enabled.toString()))

    // Weather

    /** A town was picked by name for the weather. */
    data object WeatherTownPicked : AnalyticsEvent("weather_town_picked")

    // Settings

    data class ThemeChanged(val mode: String) : AnalyticsEvent("theme_changed", mapOf("mode" to mode))

    data class LanguageChanged(val language: String) :
        AnalyticsEvent("language_changed", mapOf("language" to language))

    data class TextSizeChanged(val size: String) : AnalyticsEvent("text_size_changed", mapOf("size" to size))

    data class NotificationsToggled(val enabled: Boolean) :
        AnalyticsEvent("notifications_toggled", mapOf("enabled" to enabled.toString()))

    data object TipsRestarted : AnalyticsEvent("tips_restarted")

    /** A bottom sheet opened. */
    data class SheetOpened(val sheet: Sheet) : AnalyticsEvent("sheet_opened", mapOf("sheet" to sheet.value))

    // Bageecha Plus

    data class PlusPeriodSelected(val period: String) :
        AnalyticsEvent("plus_period_selected", mapOf("period" to period))

    // Push messages

    /** The app opened a screen from outside, such as a tapped push message. */
    data class DeepLinkOpened(val screen: String) : AnalyticsEvent("deep_link_opened", mapOf("screen" to screen))

    // App updates

    data object ForceUpdateShown : AnalyticsEvent("force_update_shown")

    data object ForceUpdateTapped : AnalyticsEvent("force_update_tapped")

    data object SoftUpdateShown : AnalyticsEvent("soft_update_shown")

    data object SoftUpdateAccepted : AnalyticsEvent("soft_update_accepted")

    data object SoftUpdateLater : AnalyticsEvent("soft_update_later")

    data object SoftUpdateRestarted : AnalyticsEvent("soft_update_restarted")

    // Announcements

    /** The Remote Config announcement banner appeared ([id] is the announcement's own id). */
    data class AnnouncementShown(val id: String) :
        AnalyticsEvent("announcement_shown", mapOf("announcement_id" to id.take(MAX_PARAM_LENGTH)))

    data class AnnouncementLinkOpened(val id: String) :
        AnalyticsEvent("announcement_link_opened", mapOf("announcement_id" to id.take(MAX_PARAM_LENGTH)))

    data class AnnouncementDismissed(val id: String) :
        AnalyticsEvent("announcement_dismissed", mapOf("announcement_id" to id.take(MAX_PARAM_LENGTH)))

    // Experiments

    /** An A/B test's variant was read where the UI branches (once per experiment and launch). */
    data class ExperimentExposure(val experiment: String, val variant: String) :
        AnalyticsEvent("experiment_exposure", mapOf("experiment" to experiment, "variant" to variant))

    // Ratings

    /** The store's rating sheet was requested (the store may still not show it). */
    data class ReviewPromptRequested(val careTasksDone: Int) :
        AnalyticsEvent("review_prompt_requested", mapOf("care_tasks_done" to countBucket(careTasksDone)))

    enum class SignInMethod(val value: String) {
        Phone("phone"),
        Google("google"),
    }

    /** Bottom sheets, for [SheetOpened]. */
    enum class Sheet(val value: String) {
        Language("language"),
        Theme("theme"),
        Reminder("reminder"),
        Town("town"),
    }

    companion object {
        /** Firebase drops parameter values longer than this. */
        const val MAX_PARAM_LENGTH = 100
        private const val FEW = 5
        private const val SOME = 20

        /** Counts as buckets ("0", "1-5", "6-20", "21+") keep a parameter's values few. */
        fun countBucket(count: Int): String = when {
            count <= 0 -> "0"
            count <= FEW -> "1-5"
            count <= SOME -> "6-20"
            else -> "21+"
        }
    }
}
