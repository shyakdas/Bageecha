package com.bageecha.feature.plant.presentation.components

import com.bageecha.feature.garden.domain.model.CareEventType

/** One row of history, already worded for the screen. */
data class HistoryRow(val title: String, val time: String, val type: CareEventType)
