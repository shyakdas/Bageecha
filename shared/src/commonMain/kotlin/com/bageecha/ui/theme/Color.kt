@file:Suppress("MagicNumber")

package com.bageecha.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * The garden palette in one theme. Light is the approved prototype; dark keeps the same greens,
 * lime and care colours, on deep green-black paper.
 *
 * Text that sits on [lime] (or on a white pill over a photo) uses [onLime], which stays dark in both
 * themes. [forest] is the heading and text green; [forestFill] is the deep green of buttons, the
 * bottom bar and hero cards, with white text on it.
 */
@Immutable
data class BageechaPalette(
    val isDark: Boolean,
    val paper: Color,
    val card: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkMuted: Color,
    val forest: Color,
    val forestFill: Color,
    val forestRaised: Color,
    val leaf: Color,
    val leafWash: Color,
    val care: Color,
    val careWash: Color,
    val careInk: Color,
    val careBorder: Color,
    val line: Color,
    val outline: Color,
    val switchOff: Color,
    val danger: Color,
    val waterInk: Color,
    val waterWash: Color,
    val feedInk: Color,
    val feedWash: Color,
    val aiInk: Color,
    val aiWash: Color,
    val shadow: Color,
    val toneMoney: Color,
    val toneTulsi: Color,
    val toneFern: Color,
    val toneHibiscus: Color,
    val toneRose: Color,
    val toneHerbs: Color,
    val toneJasmine: Color,
)

val LightPalette = BageechaPalette(
    isDark = false,
    paper = Color(0xFFF5F6F0),
    card = Color.White,
    ink = Color(0xFF12261C),
    inkSoft = Color(0xFF5B6B60),
    inkMuted = Color(0xFF7A877D),
    forest = Color(0xFF0E3B2A),
    forestFill = Color(0xFF0E3B2A),
    forestRaised = Color(0xFF14503A),
    leaf = Color(0xFF1F7A4D),
    leafWash = Color(0xFFE3F1E4),
    care = Color(0xFFF0A030),
    careWash = Color(0xFFFFF1D9),
    careInk = Color(0xFF8A4B00),
    careBorder = Color(0xFFE8C48A),
    line = Color(0xFFE3E8E1),
    outline = Color(0xFFDCE3DA),
    switchOff = Color(0xFFC5D1C8),
    danger = Color(0xFFB3261E),
    waterInk = Color(0xFF2B7FB0),
    waterWash = Color(0xFFE2F1FA),
    feedInk = Color(0xFF7A4A86),
    feedWash = Color(0xFFEFE6F3),
    aiInk = Color(0xFF2A4FA8),
    aiWash = Color(0xFFEAF2FF),
    shadow = Color(0xFF0E3B2A),
    toneMoney = Color(0xFFE2F3DA),
    toneTulsi = Color(0xFFEEF1DE),
    toneFern = Color(0xFFE1F0E6),
    toneHibiscus = Color(0xFFFBEBDD),
    toneRose = Color(0xFFFBE6EC),
    toneHerbs = Color(0xFFE3EEF6),
    toneJasmine = Color(0xFFF3F8EE),
)

val DarkPalette = BageechaPalette(
    isDark = true,
    paper = Color(0xFF0C1611),
    card = Color(0xFF16231C),
    ink = Color(0xFFE6EEE8),
    inkSoft = Color(0xFFA9B8AE),
    inkMuted = Color(0xFF85958B),
    forest = Color(0xFFD3EBDB),
    forestFill = Color(0xFF1B5741),
    forestRaised = Color(0xFF236B50),
    leaf = Color(0xFF6CCB92),
    leafWash = Color(0xFF1C3427),
    care = Color(0xFFF0A030),
    careWash = Color(0xFF3A2A12),
    careInk = Color(0xFFF5C27A),
    careBorder = Color(0xFF6B4F22),
    line = Color(0xFF26352C),
    outline = Color(0xFF34463B),
    switchOff = Color(0xFF3E5045),
    danger = Color(0xFFF2B8B5),
    waterInk = Color(0xFF8CCBF0),
    waterWash = Color(0xFF15303F),
    feedInk = Color(0xFFD4B0E0),
    feedWash = Color(0xFF2E2235),
    aiInk = Color(0xFFA9C3FF),
    aiWash = Color(0xFF1B2640),
    shadow = Color(0xFF000000),
    toneMoney = Color(0xFF1E3322),
    toneTulsi = Color(0xFF2A2F1C),
    toneFern = Color(0xFF1B3125),
    toneHibiscus = Color(0xFF3A2719),
    toneRose = Color(0xFF3A2129),
    toneHerbs = Color(0xFF1A2B38),
    toneJasmine = Color(0xFF243020),
)

/**
 * The palette on screen now. [BageechaTheme] sets it from the theme setting; the colour names below
 * read it, so every screen, shadow and drawing changes with the theme without passing it around.
 */
internal object ActivePalette {
    var current: BageechaPalette by mutableStateOf(LightPalette)
}

private val palette: BageechaPalette get() = ActivePalette.current

val Paper: Color get() = palette.paper
val Card: Color get() = palette.card
val Ink: Color get() = palette.ink
val InkSoft: Color get() = palette.inkSoft
val InkMuted: Color get() = palette.inkMuted
val Forest: Color get() = palette.forest
val ForestFill: Color get() = palette.forestFill
val ForestRaised: Color get() = palette.forestRaised
val Leaf: Color get() = palette.leaf
val LeafWash: Color get() = palette.leafWash
val Care: Color get() = palette.care
val CareWash: Color get() = palette.careWash
val CareInk: Color get() = palette.careInk
val CareBorder: Color get() = palette.careBorder
val Line: Color get() = palette.line
val Outline: Color get() = palette.outline
val SwitchOff: Color get() = palette.switchOff
val Danger: Color get() = palette.danger
val WaterInk: Color get() = palette.waterInk
val WaterWash: Color get() = palette.waterWash
val FeedInk: Color get() = palette.feedInk
val FeedWash: Color get() = palette.feedWash
val AiInk: Color get() = palette.aiInk
val AiWash: Color get() = palette.aiWash
val Shadow: Color get() = palette.shadow

// Soft tile colours behind each kind of plant.
val ToneMoney: Color get() = palette.toneMoney
val ToneTulsi: Color get() = palette.toneTulsi
val ToneFern: Color get() = palette.toneFern
val ToneHibiscus: Color get() = palette.toneHibiscus
val ToneRose: Color get() = palette.toneRose
val ToneHerbs: Color get() = palette.toneHerbs
val ToneJasmine: Color get() = palette.toneJasmine

// The same in both themes: brand lime and mint sit on deep green, and the camera is always dark.
val Lime = Color(0xFFC8F169)
val Mint = Color(0xFF8FD19E)
val MintInk = Color(0xFFCFE3D6)
val Sky = Color(0xFF7FC8F0)
val CameraDark = Color(0xFF0B1F16)

/** Text and icons on [Lime], or on a white pill over a photo: dark green in both themes. */
val OnLime = Color(0xFF0E3B2A)

/** Confetti for a saved plant: the brand lime, leaf green, care orange and mint. */
val ConfettiColors: List<Color> get() = listOf(Lime, Leaf, Care, Mint)
