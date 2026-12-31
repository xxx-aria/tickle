package app.tickle.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.data.DayEntry
import app.tickle.ui.theme.TickleTheme
import app.tickle.ui.today.TodayScreen
import app.tickle.ui.today.TodayState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class TodayScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 12, 31)

    private fun entry(id: Long, title: String, done: Boolean = false) =
        DayEntry(date, id, title, time = null, color = null, position = id.toInt(), done = done)

    private fun show(
        entries: List<DayEntry>,
        onToggle: (DayEntry) -> Unit = {},
        onAdd: (String) -> Unit = {},
    ) = compose.setContent {
        TickleTheme { TodayScreen(TodayState(date, entries), onToggle, onAdd) }
    }

    @Test
    fun showsFullUkrainianDateAndItems() {
        show(listOf(entry(1, "Почистити зуби"), entry(2, "100 скручувань", done = true)))

        compose.onNodeWithText("четвер, 31 грудня").assertIsDisplayed()
        compose.onNodeWithText("Почистити зуби").assertIsOff()
        compose.onNodeWithText("100 скручувань").assertIsOn()
    }

    @Test
    fun tappingItemTogglesIt() {
        val toggled = mutableListOf<DayEntry>()
        show(listOf(entry(1, "Почистити зуби"), entry(2, "Вітаміни")), onToggle = { toggled += it })

        compose.onNodeWithText("Вітаміни").performClick()

        assertEquals(listOf(2L), toggled.map { it.itemId })
    }

    @Test
    fun addingItemThroughSheet() {
        val added = mutableListOf<String>()
        show(emptyList(), onAdd = { added += it })

        compose.onNodeWithContentDescription("Додати").performClick()
        compose.onNodeWithText("Що зробити?").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("Прогулянка")
        compose.onNodeWithContentDescription("Зберегти").performClick()

        assertEquals(listOf("Прогулянка"), added)
    }
}
