package com.bageecha.feature.garden.domain.model

/** A plant's name and care, as the Add plant form holds them. [feedEveryDays] 0 means not fed on a schedule. */
data class PlantCare(
    val name: String,
    val kind: PlantKind = PlantKind.Money,
    val sunlight: Sunlight = Sunlight.FullSun,
    val waterEveryDays: Int = CareRanges.DEFAULT_WATER_DAYS,
    val feedEveryDays: Int = CareRanges.DEFAULT_FEED_DAYS,
)

/** The choices the Add plant form offers; a plant the AI names in the background keeps to them too. */
object CareRanges {
    val SunlightOptions = listOf(Sunlight.FullSun, Sunlight.HalfShade, Sunlight.Shade)
    const val DEFAULT_WATER_DAYS = 2
    const val DEFAULT_FEED_DAYS = 14
    const val MIN_DAYS = 1
    const val MAX_DAYS = 14
    const val FEED_STEP_DAYS = 7
    const val MAX_FEED_DAYS = 56
    const val MAX_NAME_LENGTH = 40
}
