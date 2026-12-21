package com.bageecha.feature.plant.presentation.components

import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.resources.Res
import com.bageecha.resources.sun_full
import com.bageecha.resources.sun_half
import com.bageecha.resources.sun_morning
import com.bageecha.resources.sun_shade
import org.jetbrains.compose.resources.StringResource

val Sunlight.label: StringResource
    get() = when (this) {
        Sunlight.FullSun -> Res.string.sun_full
        Sunlight.HalfShade -> Res.string.sun_half
        Sunlight.Shade -> Res.string.sun_shade
        Sunlight.Morning -> Res.string.sun_morning
    }
