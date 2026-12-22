package com.bageecha.core.config

/**
 * Text settings that can be changed remotely (Firebase Remote Config). [key] is the Remote Config
 * parameter name; [defaultValue] applies offline, on first launch and in builds without Firebase.
 */
enum class RemoteText(val key: String, val defaultValue: String) {
    /** Where the "Update now" button sends Android users. */
    StoreUrlAndroid(
        key = "store_url_android",
        defaultValue = "https://play.google.com/store/apps/details?id=io.github.shyakdas.bageecha",
    ),

    /** Where the "Update now" button sends iOS users; empty until the app is on the App Store. */
    StoreUrlIos(key = "store_url_ios", defaultValue = ""),

    /**
     * The announcement banner (outages, news). Nothing shows while [AnnouncementId] or
     * [AnnouncementMessage] is empty. Give each announcement a new id: a dismissed id stays hidden.
     */
    AnnouncementId(key = "announcement_id", defaultValue = ""),
    AnnouncementMessage(key = "announcement_message", defaultValue = ""),

    /** "info" (the default) or "warning", which shows the banner in the warning colours for outages. */
    AnnouncementLevel(key = "announcement_level", defaultValue = "info"),

    /** Optional https link the banner's button opens, with optional button text. */
    AnnouncementLinkUrl(key = "announcement_link_url", defaultValue = ""),
    AnnouncementLinkLabel(key = "announcement_link_label", defaultValue = ""),
    ;

    companion object {
        /** Every setting's default, keyed by its Remote Config name. */
        fun defaults(): Map<String, String> = entries.associate { it.key to it.defaultValue }
    }
}
