package app.tickle.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.data.BackupFile
import app.tickle.data.DayEntry
import app.tickle.ui.settings.Feedback
import app.tickle.ui.settings.SettingsActions
import app.tickle.ui.settings.SettingsScreen
import app.tickle.ui.settings.SettingsState
import app.tickle.ui.theme.Accent
import app.tickle.ui.theme.TickleTheme
import app.tickle.ui.today.TodayActions
import app.tickle.ui.today.TodayScreen
import app.tickle.ui.today.TodayState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private class Recorder : SettingsActions {
        val dark = mutableListOf<Boolean>()
        val accents = mutableListOf<Accent>()
        val hours = mutableListOf<Int>()
        var confirmed = 0
        var cancelled = 0
        override fun setDarkTheme(dark: Boolean) { this.dark += dark }
        override fun setAccent(accent: Accent) { accents += accent }
        override fun setResetHour(hour: Int) { hours += hour }
        override fun confirmImport() { confirmed++ }
        override fun cancelImport() { cancelled++ }
    }

    private fun show(state: SettingsState, actions: SettingsActions = Recorder()) = compose.setContent {
        TickleTheme(dark = state.darkTheme, accent = state.accent) { SettingsScreen(state, actions, onBack = {}) }
    }

    @Test
    fun themeSwitchTogglesDarkMode() {
        val actions = Recorder()
        show(SettingsState(darkTheme = false), actions)

        compose.onNodeWithContentDescription("Темна тема").assertIsOff().performClick()

        assertEquals(listOf(true), actions.dark)
    }

    @Test
    fun darkSwitchShowsOn() {
        show(SettingsState(darkTheme = true))
        compose.onNodeWithContentDescription("Темна тема").assertIsOn()
    }

    @Test
    fun pickingAThemeColor() {
        val actions = Recorder()
        show(SettingsState(accent = Accent.Pink), actions)

        compose.onNodeWithContentDescription("Рожевий").assertIsSelected()
        compose.onNodeWithContentDescription("Зелений").performClick()

        assertEquals(listOf(Accent.Green), actions.accents)
    }

    @Test
    fun resetHourStepsBothWays() {
        val actions = Recorder()
        show(SettingsState(resetHour = 5), actions)

        compose.onNodeWithText("05:00").assertIsDisplayed()
        compose.onNodeWithContentDescription("Пізніше").performClick()
        compose.onNodeWithContentDescription("Раніше").performClick()

        assertEquals(listOf(6, 4), actions.hours)
    }

    @Test
    fun importAsksBeforeReplacingEverything() {
        val actions = Recorder()
        val file = BackupFile(exportedAt = "2026-12-31T09:00", settings = BackupFile.Settings(5, false), items = emptyList(), entries = emptyList())
        show(SettingsState(pendingImport = file), actions)

        compose.onNodeWithText("Замінити всі дані?").assertIsDisplayed()
        compose.onNodeWithContentDescription("Зберегти").performClick()

        assertEquals(1, actions.confirmed)
    }

    @Test
    fun feedbackShowsATick() {
        show(SettingsState(feedback = Feedback.Success))
        compose.onNodeWithContentDescription("Готово").assertIsDisplayed()
    }

    @Test
    fun settingsAreReachedFromEditMode() {
        var opened = false
        compose.setContent {
            TickleTheme {
                val date = LocalDate.of(2026, 12, 31)
                TodayScreen(
                    TodayState(date, listOf(DayEntry(date, 1, "Вітаміни", null, null, 0))),
                    object : TodayActions {},
                    onOpenSettings = { opened = true },
                )
            }
        }
        compose.onNodeWithContentDescription("Налаштування").assertDoesNotExist()
        compose.onNodeWithContentDescription("Редагувати").performClick()
        compose.onNodeWithContentDescription("Налаштування").performClick()
        assertTrue(opened)
    }
}
