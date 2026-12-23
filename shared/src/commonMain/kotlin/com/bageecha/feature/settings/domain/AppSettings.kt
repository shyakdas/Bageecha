package com.bageecha.feature.settings.domain

/** The 11 app languages, written in their own script, with the English name for screen readers. */
enum class AppLanguage(val nativeName: String, val englishName: String, val tag: String) {
    English("English", "English", "en"),
    Hindi("हिन्दी", "Hindi", "hi"),
    Bengali("বাংলা", "Bengali", "bn"),
    Marathi("मराठी", "Marathi", "mr"),
    Telugu("తెలుగు", "Telugu", "te"),
    Tamil("தமிழ்", "Tamil", "ta"),
    Gujarati("ગુજરાતી", "Gujarati", "gu"),
    Urdu("اردو", "Urdu", "ur"),
    Kannada("ಕನ್ನಡ", "Kannada", "kn"),
    Odia("ଓଡ଼ିଆ", "Odia", "or"),
    Malayalam("മലയാളം", "Malayalam", "ml"),
}

/** Light or dark: follow the phone by default, or keep one by hand. */
enum class ThemeMode { System, Light, Dark }

/** The in-app text size, on top of the phone's own font size. */
enum class TextSize(val scale: Float) {
    Small(SMALL),
    Default(1f),
    Large(LARGE),
    Largest(LARGEST),
}

private const val SMALL = 0.9f
private const val LARGE = 1.15f
private const val LARGEST = 1.3f

data class AppSettings(
    val language: AppLanguage = AppLanguage.English,
    val textSize: TextSize = TextSize.Default,
    val themeMode: ThemeMode = ThemeMode.System,
    val notificationsOn: Boolean = true,
    /** The language the owner speaks to the plant helper's mic in; null follows [language]. */
    val speechLanguage: AppLanguage? = null,
) {
    /** The language the mic listens for. */
    val listensFor: AppLanguage get() = speechLanguage ?: language
}
