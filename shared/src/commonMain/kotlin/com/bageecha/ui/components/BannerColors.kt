package com.bageecha.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.Lime

/** The colours of a [BannerCard]: deep green for news, the warm care colours for a warning. */
data class BannerColors(val container: Color, val content: Color, val action: Color)

@Composable
fun newsBannerColors(): BannerColors = BannerColors(container = ForestFill, content = Color.White, action = Lime)

@Composable
fun warningBannerColors(): BannerColors = BannerColors(container = CareWash, content = CareInk, action = CareInk)
