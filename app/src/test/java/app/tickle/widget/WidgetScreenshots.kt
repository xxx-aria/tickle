package app.tickle.widget

import android.app.Activity
import android.graphics.Bitmap
import android.os.Looper
import android.view.ViewGroup
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import app.tickle.ui.theme.Accent
import app.tickle.ui.theme.tickleColors
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.data.DayEntry
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** Renders the widget's RemoteViews to app/build/screenshots for a look without a home screen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class WidgetScreenshots {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val date = LocalDate.of(2026, 12, 31)

    private fun entry(id: Long, title: String, time: Int? = null, color: Int? = null) =
        DayEntry(date, id, title, time = time, color = color, position = id.toInt())

    /**
     * Robolectric can't fill RemoteViews collections, so rows are laid out in a plain Column
     * here instead of the real LazyColumn; frame and rows are the production composables.
     */
    private class Fixed(val snapshot: WidgetSnapshot) : GlanceAppWidget() {
        override suspend fun provideGlance(context: android.content.Context, id: GlanceId) = provideContent {
            if (snapshot.pending.isEmpty()) {
                WidgetContent(snapshot)
            } else {
                val colors = tickleColors(snapshot.dark, snapshot.accent)
                WidgetFrame(colors) {
                    Column(GlanceModifier.fillMaxSize()) {
                        snapshot.pending.forEach { WidgetRow(it, snapshot.highlight(it), colors) }
                    }
                }
            }
        }
    }

    @Test
    fun widget() = snap(
        "widget",
        WidgetSnapshot(
            date,
            listOf(
                entry(2, "100 скручувань"),
                entry(3, "Вітаміни", time = 8 * 60, color = 2),
                entry(4, "Прогулянка", time = 12 * 60 + 30, color = 3),
            ),
            now = date.atTime(12, 15),
            resetHour = 5,
        ),
    )

    @Test
    fun widgetDark() = snap(
        "widget_dark",
        WidgetSnapshot(
            date,
            listOf(entry(2, "100 скручувань"), entry(3, "Вітаміни", time = 8 * 60, color = 2), entry(4, "Прогулянка", time = 12 * 60 + 30, color = 3)),
            now = date.atTime(12, 15),
            resetHour = 5,
            dark = true,
        ),
    )

    @Test
    fun widgetGreenDone() = snap("widget_green_done", WidgetSnapshot(date, emptyList(), date.atTime(20, 0), 5, accent = Accent.Green))

    @Test
    fun widgetAllDone() = snap("widget_done", WidgetSnapshot(date, emptyList(), date.atTime(20, 0), 5))

    private fun snap(name: String, snapshot: WidgetSnapshot) = runTest {
        val size = DpSize(300.dp, 200.dp)
        val views = Fixed(snapshot).compose(context, size = size)
        val density = context.resources.displayMetrics.density
        val w = (size.width.value * density).toInt()
        val h = (size.height.value * density).toInt()
        // Lists only fill in once attached to a window, so host the views in a real activity.
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val host = FrameLayout(activity)
        val view = views.apply(activity, host)
        host.addView(view, FrameLayout.LayoutParams(w, h))
        activity.setContentView(host, ViewGroup.LayoutParams(w, h))
        shadowOf(Looper.getMainLooper()).idle()
        host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        host.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        host.draw(Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
