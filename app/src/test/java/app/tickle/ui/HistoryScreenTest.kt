package app.tickle.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.data.DayEntry
import app.tickle.data.DaySummary
import app.tickle.data.Item
import app.tickle.data.ItemDraft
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
    private val jan5 = LocalDate.of(2027, 1, 5)
    private val planned = HistoryState(
        today = today,
        month = YearMonth.of(2027, 1),
        selected = jan5,
        plannedDates = setOf(jan5),
        plan = listOf(
            Item(id = 1, title = "Почистити зуби"),
            Item(id = 2, title = "Стоматолог", time = 10 * 60, position = 1, onlyDate = jan5),
        ),
    )

    private class Recorder : HistoryActions {
        val months = mutableListOf<YearMonth>()
        val selected = mutableListOf<LocalDate>()
        override fun showMonth(month: YearMonth) { months += month }
        override fun select(date: LocalDate) { selected += date }
        val added = mutableListOf<ItemDraft>()
        val updated = mutableListOf<Pair<Long, ItemDraft>>()
        override fun addPlanned(draft: ItemDraft) { added += draft }
        override fun updatePlanned(itemId: Long, draft: ItemDraft) { updated += itemId to draft }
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
    fun monthsGoBothWays() {
        val actions = Recorder()
        show(HistoryState(today), actions)

        compose.onNodeWithContentDescription("Попередній місяць").performClick()
        compose.onNodeWithContentDescription("Наступний місяць").performClick()

        assertEquals(listOf(YearMonth.of(2026, 11), YearMonth.of(2027, 1)), actions.months)
    }

    @Test
    fun comingDaysCanBeSelected() {
        val actions = Recorder()
        show(HistoryState(today, month = YearMonth.of(2027, 1)), actions)

        compose.onNodeWithContentDescription("вівторок, 5 січня").performClick()

        assertEquals(listOf(jan5), actions.selected)
    }

    @Test
    fun comingDayShowsEverydayAndPlannedItems() {
        show(planned)

        compose.onNodeWithText("Почистити зуби").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Стоматолог").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("10:00").assertIsDisplayed()
    }

    @Test
    fun addingToAComingDay() {
        val actions = Recorder()
        show(planned, actions)

        compose.onNodeWithContentDescription("Додати").performClick()
        // A plan belongs to one day, so there is nothing to choose here.
        compose.onNode(isToggleable()).assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextInput("Посилка")
        compose.onNodeWithContentDescription("Зберегти").performClick()

        assertEquals(listOf("Посилка"), actions.added.map { it.title })
    }

    @Test
    fun plannedItemsAreEditableButEverydayOnesAreNot() {
        val actions = Recorder()
        show(planned, actions)

        compose.onNodeWithText("Почистити зуби").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()

        compose.onNodeWithText("Стоматолог").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNode(hasSetTextAction()).performTextInput("Лікар")
        compose.onNodeWithContentDescription("Зберегти").performClick()

        assertEquals(listOf(2L to "Лікар"), actions.updated.map { it.first to it.second.title })
    }

    @Test
    fun todayAndPastDaysHaveNoAddButton() {
        show(HistoryState(today))
        compose.onNodeWithContentDescription("Додати").assertDoesNotExist()
    }
}
