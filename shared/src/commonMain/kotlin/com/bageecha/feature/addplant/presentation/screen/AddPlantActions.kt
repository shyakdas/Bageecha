package com.bageecha.feature.addplant.presentation.screen

import com.bageecha.feature.garden.domain.model.Sunlight

/** Everything the Add a plant form can do, grouped so the screen takes one argument for it. */
data class AddPlantActions(
    val onBack: () -> Unit = {},
    val onTakePhoto: () -> Unit = {},
    val onUseGuess: () -> Unit = {},
    val onNameChanged: (String) -> Unit = {},
    val onBedPicked: (String) -> Unit = {},
    val onSunlightPicked: (Sunlight) -> Unit = {},
    val onFewerDays: () -> Unit = {},
    val onMoreDays: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onSeeGarden: () -> Unit = {},
)
