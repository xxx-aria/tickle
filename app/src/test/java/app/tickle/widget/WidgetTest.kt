package app.tickle.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.testing.unit.hasRunCallbackClickAction
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasContentDescription
import androidx.glance.testing.unit.hasStartActivityClickAction
import androidx.glance.testing.unit.hasText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.MainActivity
import app.tickle.TickleApp
import app.tickle.container
import app.tickle.data.DayEntry
import app.tickle.data.ItemDraft
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class WidgetTest {
    private val context = ApplicationProvider.getApplicationContext<TickleApp>()
    private val date = LocalDate.of(2026, 12, 31)

    private fun entry(id: Long, title: String, time: Int? = null) =
        DayEntry(date, id, title, time = time, color = null, position = id.toInt())

    private fun snapshot(vararg pending: DayEntry) =
        WidgetSnapshot(date, pending.toList(), now = date.atTime(12, 15), resetHour = 5)

    @Test
    fun listsPendingItemsWithTimes() = runGlanceAppWidgetUnitTest {
        setContext(context)
        setAppWidgetSize(DpSize(250.dp, 180.dp))
        provideComposable { WidgetContent(snapshot(entry(1, "Вітаміни", time = 8 * 60), entry(2, "Прогулянка"))) }

        onNode(hasText("Вітаміни")).assertExists()
        onNode(hasText("08:00")).assertExists()
        onNode(hasText("Прогулянка")).assertExists()
    }

    @Test
    fun tappingTheCircleChecksAndTheRowOpensTheApp() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable { WidgetContent(snapshot(entry(7, "Вітаміни"))) }

        onNode(hasText("Вітаміни")).assertExists()
        onNode(hasContentDescription("Не виконано")).assertExists()
        // The frame and the row both open the app; only the circle runs the check.
        onAllNodes(hasStartActivityClickAction<MainActivity>()).assertCountEquals(2)
        onNode(
            hasRunCallbackClickAction<CheckAction>(
                actionParametersOf(CheckAction.ItemId to 7L, CheckAction.Date to "2026-12-31"),
            ),
        ).assertExists()
    }

    @Test
    fun allDoneShowsNoItems() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable { WidgetContent(snapshot()) }

        onNode(hasText("Вітаміни")).assertDoesNotExist()
    }

    @Test
    fun checkActionChecksTodaysItemButIgnoresStaleDays() = runTest {
        val app = context.container
        val today = app.today()
        val id = app.repo.addItem(ItemDraft("Вітаміни"), today)
        val glanceId = object : GlanceId {}

        CheckAction().onAction(context, glanceId, actionParametersOf(CheckAction.ItemId to id, CheckAction.Date to today.minusDays(1).toString()))
        assertFalse(app.repo.entriesOnce(today).single().done)

        CheckAction().onAction(context, glanceId, actionParametersOf(CheckAction.ItemId to id, CheckAction.Date to today.toString()))
        assertTrue(app.repo.entriesOnce(today).single().done)
    }
}
