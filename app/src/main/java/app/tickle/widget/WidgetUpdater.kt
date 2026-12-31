package app.tickle.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.tickle.container
import app.tickle.time.DayClock
import kotlinx.coroutines.flow.first
import java.time.Duration

/**
 * Keeps widgets current: redraws them on demand and schedules the next redraw for when a
 * highlight window opens or closes or the day resets.
 */
object WidgetUpdater {
    private const val WORK = "widget-refresh"

    suspend fun refresh(context: Context) {
        // No widgets placed: nothing to draw, and onDisabled already cancelled scheduled work.
        val ids = GlanceAppWidgetManager(context).getGlanceIds(TickleWidget::class.java)
        if (ids.isEmpty()) return
        ids.forEach { id ->
            updateAppWidgetState(context, id) { it[TickleWidget.RefreshKey] = System.currentTimeMillis() }
            TickleWidget().update(context, id)
        }
        scheduleNext(context)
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
