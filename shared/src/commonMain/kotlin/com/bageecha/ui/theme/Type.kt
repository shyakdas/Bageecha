package com.bageecha.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bageecha.resources.Res
import com.bageecha.resources.plus_jakarta_sans_bold
import com.bageecha.resources.plus_jakarta_sans_extrabold
import com.bageecha.resources.plus_jakarta_sans_medium
import com.bageecha.resources.plus_jakarta_sans_regular
import com.bageecha.resources.plus_jakarta_sans_semibold
import org.jetbrains.compose.resources.Font

/** Plus Jakarta Sans, the prototype's typeface (SIL Open Font License, see licenses/PlusJakartaSans-OFL.txt). */
@Composable
fun jakartaSans(): FontFamily = FontFamily(
    Font(Res.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(Res.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(Res.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(Res.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(Res.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

/** Normal-size type that still grows with the phone's font size and the in-app text size setting. */
@Suppress("MagicNumber")
@Composable
fun bageechaTypography(): Typography {
    val family = jakartaSans()
    fun style(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
        fontFamily = family,
        fontSize = size.sp,
        lineHeight = line.sp,
        fontWeight = weight,
        letterSpacing = tracking.sp,
        color = Ink,
    )
    return Typography(
        displayLarge = style(44, 48, FontWeight.ExtraBold, -1.0),
        displaySmall = style(32, 38, FontWeight.ExtraBold, -0.6),
        headlineMedium = style(28, 34, FontWeight.ExtraBold, -0.5),
        headlineSmall = style(24, 30, FontWeight.ExtraBold, -0.4),
        titleLarge = style(20, 26, FontWeight.ExtraBold, -0.2),
        titleMedium = style(17, 22, FontWeight.Bold),
        titleSmall = style(15, 20, FontWeight.Bold),
        bodyLarge = style(16, 24, FontWeight.Medium),
        bodyMedium = style(15, 22, FontWeight.Medium),
        bodySmall = style(13, 18, FontWeight.Medium),
        labelLarge = style(16, 20, FontWeight.Bold),
        labelMedium = style(14, 18, FontWeight.Bold),
        labelSmall = style(11, 14, FontWeight.ExtraBold, 0.2),
    )
}
