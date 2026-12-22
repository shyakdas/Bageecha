package com.bageecha

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.domain.ReminderType
import com.bageecha.feature.reminders.presentation.components.ReminderRow
import com.bageecha.feature.settings.presentation.SettingsUiState
import com.bageecha.feature.settings.presentation.screen.SettingsActions
import com.bageecha.feature.settings.presentation.screen.SettingsScreen
import com.bageecha.feature.today.presentation.components.CareTaskCard
import com.bageecha.ui.motion.LocalReduceMotion
import com.bageecha.ui.theme.BageechaTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What TalkBack hears: titles are headings, switches carry their label, cards read as one item and
 * buttons that repeat on every card name their plant. Runs in English on the emulator.
 */
@RunWith(AndroidJUnit4::class)
class ScreenReaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsTitleIsAHeadingAndNotificationsRowIsOneSwitch() {
        show { SettingsScreen(SettingsUiState(), SettingsActions()) }

        composeRule.onNodeWithText("Settings").assert(isHeading())
        // The whole row is the switch, so its label and its state are read together.
        composeRule.onNode(isToggleable() and hasRole(Role.Switch) and hasText("Notifications")).assertExists()
    }

    @Test
    fun careCardButtonNamesThePlantAndTheCardOpensIt() {
        val task = CareTask("tulsi", "Tulsi", "Terrace pots", PlantKind.Tulsi, CareAction.Water)
        show { CareTaskCard(task, onToggleDone = {}, onOpenPlant = {}) }

        composeRule.onAllNodesWithContentDescription("Tulsi, Mark watered").assertCountEquals(1)
        composeRule.onNode(hasText("Tulsi") and hasClickLabel("Open plant")).assertExists()
    }

    @Test
    fun reminderSwitchSaysWhichReminderItTurnsOff() {
        val reminder =
            Reminder(
                "1",
                LocalTime(7, 0),
                ReminderType.Water,
                bedName = "Terrace pots",
                days = DayOfWeek.entries.toSet(),
            )
        show { ReminderRow(reminder, onToggle = {}, onEdit = {}) }

        composeRule
            .onNode(hasRole(Role.Switch) and hasContentDescription("Water · Terrace pots", substring = true))
            .assertExists()
        composeRule.onNode(hasClickLabel("Edit reminder") and hasContentDescription("Every day", substring = true))
            .assertExists()
    }

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                BageechaTheme(dark = false, content = content)
            }
        }
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun hasClickLabel(label: String) = SemanticsMatcher("onClick label is $label") { node ->
        node.config.getOrElseNullable(SemanticsActions.OnClick) { null }?.label == label
    }
}
