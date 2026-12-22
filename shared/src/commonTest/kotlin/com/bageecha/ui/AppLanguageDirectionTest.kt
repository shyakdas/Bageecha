package com.bageecha.ui

import androidx.compose.ui.unit.LayoutDirection
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.ui.locale.layoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals

class AppLanguageDirectionTest {
    @Test
    fun onlyUrduReadsRightToLeft() {
        AppLanguage.entries.forEach { language ->
            val expected = if (language == AppLanguage.Urdu) LayoutDirection.Rtl else LayoutDirection.Ltr
            assertEquals(expected, language.layoutDirection, language.name)
        }
    }
}
