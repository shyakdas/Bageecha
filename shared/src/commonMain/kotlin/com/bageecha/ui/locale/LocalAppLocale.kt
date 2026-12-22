package com.bageecha.ui.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.bageecha.core.format.DateNames
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.resources.Res
import com.bageecha.resources.date_days_full
import com.bageecha.resources.date_days_short
import com.bageecha.resources.date_months_full
import com.bageecha.resources.date_months_short
import com.bageecha.resources.time_am
import com.bageecha.resources.time_pm
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/**
 * The language the app's own screens use, set from Settings rather than from the phone.
 * Compose resources look strings up by the platform locale, so each platform swaps that locale
 * (Android: the default locale and the configuration; iOS: AppleLanguages).
 */
expect object LocalAppLocale {
    @Composable
    infix fun provides(languageTag: String): ProvidedValue<*>
}

/**
 * Makes strings looked up away from the screens (`getString`, as for notification text) use
 * [languageTag]. The screens' own [LocalAppLocale] does the same while they show.
 */
expect fun useResourceLanguage(languageTag: String)

/** Day, month and AM/PM words in the app language, for [com.bageecha.core.format.DateFormats]. */
val LocalDateNames = staticCompositionLocalOf { DateNames.English }

/** Right to left for Urdu, left to right for every other app language. */
val AppLanguage.layoutDirection: LayoutDirection
    get() = if (this == AppLanguage.Urdu) LayoutDirection.Rtl else LayoutDirection.Ltr

/**
 * Runs [content] in the chosen [language]: strings, and the reading direction.
 *
 * Compose resources cache each looked-up string against the locale, the theme and [LocalDensity],
 * and nothing tells them the platform locale changed. Handing down a density that carries the
 * language makes every string on screen look itself up again the moment the person picks another
 * language, without throwing away the screens, their state or the back stack.
 */
@Composable
fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalAppLocale provides language.tag,
        LocalLayoutDirection provides language.layoutDirection,
        LocalDensity provides LanguageDensity(density.density, density.fontScale, language.tag),
    ) {
        CompositionLocalProvider(LocalDateNames provides dateNames(), content = content)
    }
}

@Composable
private fun dateNames(): DateNames = DateNames(
    daysFull = stringArrayResource(Res.array.date_days_full),
    daysShort = stringArrayResource(Res.array.date_days_short),
    monthsFull = stringArrayResource(Res.array.date_months_full),
    monthsShort = stringArrayResource(Res.array.date_months_short),
    am = stringResource(Res.string.time_am),
    pm = stringResource(Res.string.time_pm),
)

/** The screen density as it is, tagged with the app language (see [ProvideAppLanguage]). */
private data class LanguageDensity(
    override val density: Float,
    override val fontScale: Float,
    val languageTag: String,
) : Density
