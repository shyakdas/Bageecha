package com.bageecha.feature.bed.presentation.screen

/** What the bed page can change: its name, or the bed itself. */
data class BedActions(
    val onAskRename: () -> Unit = {},
    val onNameChange: (String) -> Unit = {},
    val onSaveName: () -> Unit = {},
    val onAskDelete: () -> Unit = {},
    val onConfirmDelete: () -> Unit = {},
    val onCloseDialog: () -> Unit = {},
)
