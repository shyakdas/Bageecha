@file:Suppress("MagicNumber")

package com.bageecha.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Spacing, corner and size tokens shared by every screen. */
object Dimens {
    val ScreenPadding = 20.dp
    val Gap2 = 2.dp
    val Gap4 = 4.dp
    val Gap6 = 6.dp
    val Gap8 = 8.dp
    val Gap10 = 10.dp
    val Gap12 = 12.dp
    val Gap14 = 14.dp
    val Gap16 = 16.dp
    val Gap20 = 20.dp
    val Gap24 = 24.dp
    val Gap32 = 32.dp
    val MinTouch = 48.dp
    val ButtonHeight = 56.dp
    val IconSmall = 16.dp
    val Icon = 22.dp
    val IconLarge = 28.dp
    val BottomBarHeight = 68.dp
    val BottomBarClearance = 104.dp
    val Elevation = 10.dp
}

object Shapes {
    val Card = RoundedCornerShape(24.dp)
    val Tile = RoundedCornerShape(18.dp)
    val Button = RoundedCornerShape(18.dp)
    val Small = RoundedCornerShape(14.dp)
    val Pill = RoundedCornerShape(999.dp)
    val Sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
}
