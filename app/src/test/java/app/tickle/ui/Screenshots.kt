package app.tickle.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.data.DayEntry
import app.tickle.data.Item
import app.tickle.data.ItemDraft
import app.tickle.data.DaySummary
import app.tickle.ui.history.HistoryActions
import app.tickle.ui.history.HistoryScreen
import app.tickle.ui.history.HistoryState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.tickle.ui.theme.Accent
import app.tickle.ui.theme.TickleTheme
import app.tickle.ui.settings.ConfirmImportCard
import app.tickle.ui.settings.SettingsActions
import app.tickle.ui.settings.SettingsScreen
import app.tickle.ui.settings.SettingsState
import app.tickle.ui.today.ItemForm
import app.tickle.ui.today.NoteForm
import app.tickle.ui.today.TimePickerCard
import app.tickle.ui.today.TodayActions
import app.tickle.ui.today.TodayScreen
import app.tickle.ui.today.TodayState
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * Renders key screens to app/build/screenshots so the UI can be eyeballed without a device.
 * Not an assertion test; it only fails if rendering breaks.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class Screenshots {
    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 12, 31)

    private fun entry(
        id: Long,
        title: String,
        done: Boolean = false,
        time: Int? = null,
        color: Int? = null,
        note: String? = null,
    ) = DayEntry(date, id, title, time = time, color = color, position = id.toInt(), done = done, note = note)

    private val sample = listOf(
        entry(1, "Почистити зуби", done = true, color = 4),
        entry(2, "100 скручувань", done = true, note = "зробила 120"),
        entry(3, "Вітаміни", time = 8 * 60, color = 2),
        entry(4, "Прогулянка", time = 12 * 60 + 30, color = 3),
        entry(5, "Подзвонити мамі", done = true, color = 0),
    )

    private val noActions = object : TodayActions {}

    @Test
    fun today() = snap("today") { TodayScreen(TodayState(date, sample), noActions) }

    /** At 12:15 the walk (12:30) is due and the unchecked vitamins (08:00) were missed. */
    @Test
    fun todayHighlights() = snap("today_highlights") {
        TodayScreen(TodayState(date, sample, now = date.atTime(12, 15)), noActions)
    }

    @Test
    fun todayEmpty() = snap("today_empty") { TodayScreen(TodayState(date, emptyList()), noActions) }

    @Test
    fun editMode() = snap("edit_mode", { compose.onNodeWithContentDescription("Редагувати").performClick() }) {
        TodayScreen(TodayState(date, sample, oneTimeIds = setOf(5)), noActions)
    }

    @Test
    fun history() = snap("history") {
        val month = java.time.YearMonth.of(2026, 12)
        val summaries = (1..31).mapNotNull { day ->
            val d = month.atDay(day)
            val done = listOf(5, 5, 3, 5, 0, 5, 4, 5, 5, 2, 5, 5, 5, 1)[day % 14]
            d to DaySummary(d, 5, done)
        }.toMap()
        HistoryScreen(
            HistoryState(today = date, selected = date.minusDays(3), summaries = summaries, entries = sample),
            object : HistoryActions {},
            onBack = {},
        )
    }

    @Test
    fun plan() = snap("plan") {
        val day = LocalDate.of(2027, 1, 5)
        HistoryScreen(
            HistoryState(
                today = LocalDate.of(2027, 1, 1),
                selected = day,
                summaries = mapOf(LocalDate.of(2027, 1, 1) to DaySummary(LocalDate.of(2027, 1, 1), 5, 3)),
                plannedDates = setOf(day, LocalDate.of(2027, 1, 14), LocalDate.of(2027, 1, 22)),
                plan = listOf(
                    Item(1, "Почистити зуби", color = 4),
                    Item(2, "100 скручувань"),
                    Item(3, "Вітаміни", time = 8 * 60, color = 2),
                    Item(4, "Стоматолог", time = 10 * 60, color = 0, onlyDate = day),
                ),
            ),
            object : HistoryActions {},
            onBack = {},
        )
    }

    @Test
    fun settings() = snap("settings") {
        SettingsScreen(SettingsState(darkTheme = false, resetHour = 5), object : SettingsActions {}, onBack = {})
    }

    @Test
    fun settingsDark() = snap("settings_dark", dark = true) {
        SettingsScreen(SettingsState(darkTheme = true, resetHour = 5), object : SettingsActions {}, onBack = {})
    }

    @Test
    fun settingsGreen() = snap("settings_green", accent = Accent.Green) {
        SettingsScreen(SettingsState(accent = Accent.Green), object : SettingsActions {}, onBack = {})
    }

    @Test
    fun todayGreen() = snap("today_green", accent = Accent.Green) {
        TodayScreen(TodayState(date, sample, now = date.atTime(12, 15)), noActions)
    }

    @Test
    fun todayLavenderDark() = snap("today_lavender_dark", dark = true, accent = Accent.Lavender) {
        TodayScreen(TodayState(date, sample, now = date.atTime(12, 15)), noActions)
    }

    @Test
    fun todayDark() = snap("today_dark", dark = true) {
        TodayScreen(TodayState(date, sample, now = date.atTime(12, 15)), noActions)
    }

    @Test
    fun historyDark() = snap("history_dark", dark = true) {
        HistoryScreen(
            HistoryState(today = date, selected = date, entries = sample),
            object : HistoryActions {},
            onBack = {},
        )
    }

    @Test
    fun importConfirm() = snap("import_confirm") {
        Box(Modifier.fillMaxSize()) {
            SettingsScreen(SettingsState(), object : SettingsActions {}, onBack = {})
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)).padding(32.dp),
            ) { ConfirmImportCard(onConfirm = {}, onCancel = {}) }
        }
    }

    // Dialog windows don't render in Robolectric, so sheets and dialogs are drawn inline over a scrim.

    @Test
    fun itemSheet() = snap("item_sheet") {
        OverScrim(Alignment.BottomCenter) {
            Surface(color = TickleTheme.colors.card, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
                ItemForm(
                    initial = ItemDraft("Вітаміни", time = 8 * 60, color = 2, repeats = false),
                    onSave = {},
                    onDelete = {},
                    modifier = Modifier.padding(top = 28.dp),
                )
            }
        }
    }

    @Test
    fun noteSheet() = snap("note_sheet") {
        OverScrim(Alignment.BottomCenter) {
            Surface(color = TickleTheme.colors.card, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
                NoteForm(title = "100 скручувань", initial = "зробила 120", onSave = {}, modifier = Modifier.padding(top = 28.dp))
            }
        }
    }

    @Test
    fun timePicker() = snap("time_picker") {
        OverScrim(Alignment.Center) { TimePickerCard(initial = 8 * 60, onPick = {}, onDismiss = {}) }
    }

    @Composable
    private fun OverScrim(alignment: Alignment, content: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize()) {
            TodayScreen(TodayState(date, sample), noActions)
            Box(
                contentAlignment = alignment,
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)).padding(horizontal = if (alignment == Alignment.Center) 24.dp else 0.dp),
            ) { content() }
        }
    }

    private fun snap(
        name: String,
        setup: () -> Unit = {},
        dark: Boolean = false,
        accent: Accent = Accent.Pink,
        content: @Composable () -> Unit,
    ) {
        compose.setContent { TickleTheme(dark = dark, accent = accent, content = content) }
        compose.waitForIdle()
        setup()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.saveAll(name)
    }
}

/** Saves every window (main screen, sheets, dialogs) as name.png, name_1.png, ... */
fun ComposeContentTestRule.saveAll(name: String) {
    val dir = File("build/screenshots").apply { mkdirs() }
    val roots = onAllNodes(isRoot())
    roots.fetchSemanticsNodes()
        .mapIndexedNotNull { i, node -> i.takeIf { node.size.width > 0 && node.size.height > 0 } }
        .forEachIndexed { n, i ->
            val bitmap = roots[i].captureToImage().asAndroidBitmap()
            val file = File(dir, if (n == 0) "$name.png" else "${name}_$n.png")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
}
