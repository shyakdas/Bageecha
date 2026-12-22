package com.bageecha.ui.accessibility

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/**
 * Marks a screen, sheet or section title as a heading, so TalkBack and VoiceOver users can jump
 * between headings (TalkBack reading controls, VoiceOver rotor "Headings").
 */
fun Modifier.asHeading(): Modifier = semantics { heading() }

/** Asks the screen reader to read this part again, politely, whenever its text changes. */
fun Modifier.announceChanges(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }

/** Replaces what a screen reader says for this element, such as a button whose text alone is unclear. */
fun Modifier.spokenAs(label: String): Modifier = semantics { contentDescription = label }
