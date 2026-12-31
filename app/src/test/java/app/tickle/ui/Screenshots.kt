package app.tickle.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.data.DayEntry
import app.tickle.ui.theme.TickleTheme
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

    private fun entry(id: Long, title: String, done: Boolean = false, note: String? = null) =
        DayEntry(date, id, title, time = null, color = null, position = id.toInt(), done = done, note = note)

    private val sample = listOf(
        entry(1, "Почистити зуби", done = true),
        entry(2, "100 скручувань"),
        entry(3, "Вітаміни"),
        entry(4, "Прогулянка"),
        entry(5, "Подзвонити мамі", done = true),
    )

    @Test
    fun today() = snap("today") { TodayScreen(TodayState(date, sample), {}, {}) }

    @Test
    fun todayEmpty() = snap("today_empty") { TodayScreen(TodayState(date, emptyList()), {}, {}) }

    private fun snap(name: String, content: @Composable () -> Unit) {
        compose.setContent { TickleTheme(content = content) }
        compose.waitForIdle()
        compose.saveAll(name)
    }
}

/** Saves every window (main screen, sheets, dialogs) as name.png, name_1.png, ... */
fun ComposeContentTestRule.saveAll(name: String) {
    val dir = File("build/screenshots").apply { mkdirs() }
    onAllNodes(isRoot()).fetchSemanticsNodes().indices.forEach { i ->
        val bitmap = onAllNodes(isRoot())[i].captureToImage().asAndroidBitmap()
        val file = File(dir, if (i == 0) "$name.png" else "${name}_$i.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
