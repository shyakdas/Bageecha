package com.bageecha.feature.addplant.presentation.screen

import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight

/** Everything the Add a plant form can do, grouped so the screen takes one argument for it. */
data class AddPlantActions(
    val onBack: () -> Unit = {},
    val onKindPicked: (PlantKind) -> Unit = {},
    val onNameChanged: (String) -> Unit = {},
    val onBedChanged: (String) -> Unit = {},
    val onSunlightPicked: (Sunlight) -> Unit = {},
    val onFewerDays: () -> Unit = {},
    val onMoreDays: () -> Unit = {},
    val onFewerFeedDays: () -> Unit = {},
    val onMoreFeedDays: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onSeeGarden: () -> Unit = {},
    val onPhotoTaken: (ByteArray?) -> Unit = {},
)
