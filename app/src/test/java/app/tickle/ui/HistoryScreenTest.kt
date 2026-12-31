package app.tickle.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.data.DayEntry
import app.tickle.data.DaySummary
import app.tickle.ui.history.HistoryActions
import app.tickle.ui.history.HistoryScreen
import app.tickle.ui.history.HistoryState
import app.tickle.ui.theme.TickleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 31)
    private val dec28 = LocalDate.of(2026, 12, 28)

    private class Recorder : HistoryActions {
        val months = mutableListOf<YearMonth>()
        val selected = mutableListOf<LocalDate>()
        override fun showMonth(month: YearMonth) { months += month }
        override fun select(date: LocalDate) { selected += date }
    }

    private fun show(state: HistoryState, actions: HistoryActions = Recorder()) = compose.setContent {
        TickleTheme { HistoryScreen(state, actions, onBack = {}) }
    }

    @Test
    fun showsMonthWeekdaysAndSelectedDay() {
        show(
            HistoryState(
                today = today,
                selected = dec28,
                summaries = mapOf(dec28 to DaySummary(dec28, 2, 2)),
                entries = listOf(
                    DayEntry(dec28, 1, "100 скручувань", null, null, 0, done = true, note = "зробила 120"),
                    DayEntry(dec28, 2, "Вітаміни", null, null, 1, done = false),
                ),
            ),
        )

        compose.onNodeWithText("грудень 2026").assertIsDisplayed()
        compose.onNodeWithText("пн").assertIsDisplayed()
        compose.onNodeWithText("нд").assertIsDisplayed()
        // The day's list sits below the calendar; scroll to it on the small test screen.
        compose.onNodeWithText("понеділок, 28 грудня").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("100 скручувань").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("зробила 120").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Вітаміни").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tappingADaySelectsIt() {
        val actions = Recorder()
        show(HistoryState(today), actions)

        compose.onNodeWithContentDescription("понеділок, 28 грудня").performClick()

        assertEquals(listOf(dec28), actions.selected)
    }

    @Test
    fun canGoBackButNotPastTheCurrentMonth() {
        val actions = Recorder()
        show(HistoryState(today), actions)

        compose.onNodeWithContentDescription("Наступний місяць").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Попередній місяць").performClick()

        assertEquals(listOf(YearMonth.of(2026, 11)), actions.months)
    }
}
