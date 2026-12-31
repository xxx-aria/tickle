package app.tickle.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.data.DayEntry
import app.tickle.data.ItemDraft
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
class TodayScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 12, 31)

    private fun entry(id: Long, title: String, done: Boolean = false, time: Int? = null, note: String? = null) =
        DayEntry(date, id, title, time = time, color = null, position = id.toInt(), done = done, note = note)

    /** Records every action the screen fires. */
    private class Recorder : TodayActions {
        val toggled = mutableListOf<Long>()
        val notes = mutableListOf<Pair<Long, String?>>()
        val added = mutableListOf<ItemDraft>()
        val updated = mutableListOf<Pair<Long, ItemDraft>>()
        val deleted = mutableListOf<Long>()
        val reordered = mutableListOf<List<Long>>()
        override fun toggle(entry: DayEntry) { toggled += entry.itemId }
        override fun setNote(entry: DayEntry, note: String?) { notes += entry.itemId to note }
        override fun add(draft: ItemDraft) { added += draft }
        override fun update(itemId: Long, draft: ItemDraft) { updated += itemId to draft }
        override fun delete(itemId: Long) { deleted += itemId }
        override fun reorder(itemIds: List<Long>) { reordered += itemIds }
    }

    private fun show(entries: List<DayEntry>, actions: TodayActions = Recorder(), oneTime: Set<Long> = emptySet()) =
        compose.setContent {
            TickleTheme { TodayScreen(TodayState(date, entries, oneTimeIds = oneTime), actions) }
        }

    @Test
    fun showsFullUkrainianDateItemsAndTimes() {
        show(listOf(entry(1, "Почистити зуби"), entry(2, "100 скручувань", done = true), entry(3, "Вітаміни", time = 8 * 60)))

        compose.onNodeWithText("четвер, 31 грудня").assertIsDisplayed()
        compose.onNodeWithText("Почистити зуби").assertIsOff()
        compose.onNodeWithText("100 скручувань").assertIsOn()
        compose.onNodeWithText("08:00").assertIsDisplayed()
    }

    @Test
    fun tappingItemTogglesIt() {
        val actions = Recorder()
        show(listOf(entry(1, "Почистити зуби"), entry(2, "Вітаміни")), actions)

        compose.onNodeWithText("Вітаміни").performClick()

        assertEquals(listOf(2L), actions.toggled)
    }

    @Test
    fun addButtonIsHiddenUntilEditModeWhenListHasItems() {
        show(listOf(entry(1, "Почистити зуби")))

        compose.onNodeWithContentDescription("Додати").assertDoesNotExist()
        compose.onNodeWithContentDescription("Редагувати").performClick()
        compose.onNodeWithContentDescription("Додати").assertIsDisplayed()
        compose.onNodeWithContentDescription("Перетягнути").assertIsDisplayed()
    }

    @Test
    fun addingItemFromEmptyList() {
        val actions = Recorder()
        show(emptyList(), actions)

        compose.onNodeWithContentDescription("Додати").performClick()
        compose.onNodeWithText("Що зробити?").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("Прогулянка")
        compose.onNodeWithContentDescription("Колір 4").performClick()
        compose.onNodeWithContentDescription("Зберегти").performClick()

        assertEquals(listOf(ItemDraft("Прогулянка", time = null, color = 3)), actions.added)
    }

    @Test
    fun editModeTapOpensFilledFormInsteadOfChecking() {
        val actions = Recorder()
        show(listOf(entry(1, "Вітаміни", time = 8 * 60)), actions)

        compose.onNodeWithContentDescription("Редагувати").performClick()
        compose.onNodeWithText("Вітаміни").performClick()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNode(hasSetTextAction()).performTextInput("Вітамін D")
        compose.onNodeWithContentDescription("Прибрати час").performClick()
        compose.onNodeWithContentDescription("Зберегти").performClick()

        assertTrue(actions.toggled.isEmpty())
        assertEquals(listOf(1L to ItemDraft("Вітамін D", time = null, color = null)), actions.updated)
    }

    @Test
    fun deletingNeedsTwoTaps() {
        val actions = Recorder()
        show(listOf(entry(1, "Вітаміни")), actions)

        compose.onNodeWithContentDescription("Редагувати").performClick()
        compose.onNodeWithText("Вітаміни").performClick()
        compose.onNodeWithContentDescription("Видалити").performClick()
        assertTrue(actions.deleted.isEmpty())
        compose.onNodeWithContentDescription("Видалити").performClick()

        assertEquals(listOf(1L), actions.deleted)
    }

    @Test
    fun draggingGripReordersItems() {
        val actions = Recorder()
        show(listOf(entry(1, "A"), entry(2, "B"), entry(3, "C")), actions)

        compose.onNodeWithContentDescription("Редагувати").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Перетягнути", useUnmergedTree = true)[0].performTouchInput {
            // One row (~66dp) plus the 8dp gap moves A just below B.
            val step = 74.dp.toPx() / 20
            down(center)
            repeat(20) { moveBy(Offset(0f, step)); advanceEventTime(16) }
            up()
        }
        compose.waitForIdle()

        assertEquals(1, actions.reordered.size)
        assertEquals(listOf(2L, 1L, 3L), actions.reordered.single())
    }

    @Test
    fun noteIsShownUnderItem() {
        show(listOf(entry(1, "100 скручувань", done = true, note = "зробила 120")))

        compose.onNodeWithText("зробила 120", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun longPressOpensNoteWithoutChecking() {
        val actions = Recorder()
        show(listOf(entry(1, "100 скручувань", note = "зробила 100")), actions)

        compose.onNodeWithText("100 скручувань").performTouchInput { longClick() }
        compose.onNode(hasSetTextAction()).assertTextEquals("зробила 100")
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNode(hasSetTextAction()).performTextInput("зробила 120")
        compose.onNodeWithContentDescription("Зберегти").performClick()

        assertTrue(actions.toggled.isEmpty())
        assertEquals(listOf(1L to "зробила 120"), actions.notes)
    }

    @Test
    fun longPressInEditModeDoesNotOpenNote() {
        show(listOf(entry(1, "100 скручувань")))

        compose.onNodeWithContentDescription("Редагувати").performClick()
        compose.onNodeWithText("100 скручувань").performTouchInput { longClick() }

        compose.onNodeWithText("Нотатка").assertDoesNotExist()
    }

    @Test
    fun newItemsRepeatByDefaultAndCanBeMadeOneTime() {
        val actions = Recorder()
        show(emptyList(), actions)

        compose.onNodeWithContentDescription("Додати").performClick()
        compose.onNodeWithContentDescription("Щодня").assertIsOn()
        compose.onNode(hasSetTextAction()).performTextInput("Зателефонувати в банк")
        compose.onNodeWithContentDescription("Щодня").performClick()
        compose.onNodeWithContentDescription("Зберегти").performClick()

        assertEquals(listOf(ItemDraft("Зателефонувати в банк", repeats = false)), actions.added)
    }

    @Test
    fun oneTimeItemsShowASparkleInEditModeOnly() {
        show(listOf(entry(1, "Вітаміни"), entry(2, "Банк")), oneTime = setOf(2))

        compose.onNodeWithContentDescription("Лише сьогодні", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Редагувати").performClick()
        compose.onNodeWithContentDescription("Лише сьогодні", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun editingAOneTimeItemShowsTheSwitchOff() {
        val actions = Recorder()
        show(listOf(entry(2, "Банк")), actions, oneTime = setOf(2))

        compose.onNodeWithContentDescription("Редагувати").performClick()
        compose.onNodeWithText("Банк").performClick()
        compose.onNodeWithContentDescription("Щодня").assertIsOff().performClick()
        compose.onNodeWithContentDescription("Зберегти").performClick()

        assertEquals(listOf(2L to ItemDraft("Банк", repeats = true)), actions.updated)
    }
}
