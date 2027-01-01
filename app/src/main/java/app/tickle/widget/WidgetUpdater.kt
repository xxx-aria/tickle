package app.tickle.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.compose
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.tickle.container
import app.tickle.tickleApp
import app.tickle.time.DayClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration

/**
 * Keeps widgets current: redraws them on demand and schedules the next redraw for when a
 * highlight window opens or closes or the day resets.
 *
 * Widgets are drawn right here with [compose] and pushed with [AppWidgetManager.updateAppWidget]
 * rather than through GlanceAppWidget.update(): that runs every redraw as a WorkManager job, which
 * Android may hold back for a long time while the app isn't on screen, so changes never showed up.
 */
object WidgetUpdater {
    private const val TAG = "TickleWidget"
    private const val WORK = "widget-refresh"

    /** compose() must not run twice at once for the same widget. */
    private val drawing = Mutex()

    suspend fun refresh(context: Context) {
        // Asked of the system directly: Glance's own lookup goes through a cached store of its own.
        val appWidgets = AppWidgetManager.getInstance(context)
        val ids = appWidgets.getAppWidgetIds(ComponentName(context, TickleWidgetReceiver::class.java))
        // No widgets placed: nothing to draw, and onDisabled already cancelled scheduled work.
        if (ids.isEmpty()) return
        val glance = GlanceAppWidgetManager(context)
        drawing.withLock {
            ids.forEach { appWidgetId ->
                try {
                    val id = glance.getGlanceIdBy(appWidgetId)
                    val views = TickleWidget().compose(context, id, options = appWidgets.getAppWidgetOptions(appWidgetId))
                    appWidgets.updateAppWidget(appWidgetId, views)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Couldn't redraw widget $appWidgetId", e)
                }
            }
        }
        scheduleNext(context)
    }

    /** Redraws soon from a receiver callback, without waiting on WorkManager. */
    fun refreshSoon(context: Context) {
        context.tickleApp.scope.launch { refresh(context) }
    }

    /** Runs [refresh] in the background after [delay]. */
    fun enqueue(context: Context, delay: Duration = Duration.ZERO) {
        val request = OneTimeWorkRequestBuilder<RefreshWorker>().setInitialDelay(delay).build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }

    private suspend fun scheduleNext(context: Context) {
        val app = context.container
        val hour = app.settings.resetHour.first()
        val now = app.time.now()
        val times = app.repo.entriesOnce(DayClock.logicalDate(now, hour))
            .filterNot { it.done }
            .mapNotNull { it.time }
        val next = DayClock.nextChange(times, now, hour)
        enqueue(context, Duration.between(now, next).plusSeconds(2))
    }

    class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            refresh(applicationContext)
            return Result.success()
        }
    }
}
