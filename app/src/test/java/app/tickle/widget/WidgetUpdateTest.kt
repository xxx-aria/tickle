package app.tickle.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Looper
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.awaitCancellation
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import app.tickle.TickleApp
import app.tickle.container
import app.tickle.data.ItemDraft
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/**
 * End to end: a placed widget and the app changing the database, with all background work held
 * back the way a phone may defer it while the app isn't on screen. Reads what the widget actually
 * published.
 */
@RunWith(AndroidJUnit4::class)
class WidgetUpdateTest {
    private val context = ApplicationProvider.getApplicationContext<TickleApp>()
    private val manager = AppWidgetManager.getInstance(context)
    private val widgetId = 42

    @Before
    fun setUp() {
        val factory = object : WorkerFactory() {
            override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters): ListenableWorker =
                Deferred(appContext, workerParameters)
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).setWorkerFactory(factory).build(),
        )
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName(context, TickleWidgetReceiver::class.java)
            minWidth = 600
            minHeight = 400
        }
        shadowOf(manager).addBoundWidget(widgetId, info)
    }

    @Test
    fun widgetFollowsChangesMadeInTheApp() {
        val app = context.container
        val today = runBlocking { app.today() }
        val vitamins = runBlocking { app.repo.addItem(ItemDraft("Вітаміни"), today) }
        runBlocking { app.repo.addItem(ItemDraft("Прогулянка"), today) }

        runBlocking { WidgetUpdater.refresh(context) }
        pumpUntil("first draw") { titles() == listOf("Вітаміни", "Прогулянка") }

        // Changes made in the app reach the widget without anyone asking for a redraw.
        runBlocking { app.repo.setDone(today, vitamins, true) }
        pumpUntil("checking in the app") { titles() == listOf("Прогулянка") }

        pump(Duration.ofSeconds(1))
        runBlocking { app.repo.addItem(ItemDraft("Зателефонувати"), today) }
        pumpUntil("adding in the app") { titles() == listOf("Прогулянка", "Зателефонувати") }
    }

    private fun pump(time: Duration) {
        val end = System.currentTimeMillis() + time.toMillis()
        while (System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            Thread.sleep(25)
        }
    }

    private fun pumpUntil(what: String, timeout: Duration = Duration.ofSeconds(8), done: () -> Boolean) {
        val end = System.currentTimeMillis() + timeout.toMillis()
        while (System.currentTimeMillis() < end) {
            if (done()) return
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            Thread.sleep(25)
        }
        assertEquals("widget after $what", true, done().also { if (!it) println("WIDGET titles: ${titles()}") })
    }

    /** Item titles in the widget's last published RemoteViews. */
    private fun titles(): List<String> {
        val infos = field(shadowOf(manager), "widgetInfos") as Map<*, *>
        val views = infos[widgetId]?.let { field(it, "lastRemoteViews") } as? RemoteViews ?: return emptyList()
        return buildList { collectTexts(views, this) }.filterNot { it.matches(Regex("\\d\\d:\\d\\d")) }.distinct()
    }

    private fun collectTexts(views: RemoteViews, out: MutableList<String>) {
        (field(views, "mSizedRemoteViews") as? List<*>)?.filterIsInstance<RemoteViews>()?.firstOrNull()?.let {
            collectTexts(it, out)
            return
        }
        (field(views, "mActions") as? List<*>)?.filterNotNull()?.forEach { action ->
            (field(action, "mNestedViews") as? RemoteViews)?.let { collectTexts(it, out) }
            (field(action, "mItems") as? RemoteViews.RemoteCollectionItems)?.let { items ->
                (0 until items.itemCount).forEach { collectTexts(items.getItemView(it), out) }
            }
            if (field(action, "mMethodName") == "setText") (field(action, "mValue") as? CharSequence)?.let { out += it.toString() }
        }
    }

    private fun field(target: Any, name: String): Any? =
        generateSequence<Class<*>>(target.javaClass) { it.superclass }.firstNotNullOfOrNull { type ->
            runCatching { type.getDeclaredField(name).apply { isAccessible = true }.get(target) }.getOrNull()
        }

    private class Deferred(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result = awaitCancellation()
    }
}
