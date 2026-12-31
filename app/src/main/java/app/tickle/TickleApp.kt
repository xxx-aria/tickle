package app.tickle

import android.app.Application
import android.content.Context
import app.tickle.data.Repository
import app.tickle.data.SettingsStore
import app.tickle.data.TickleDb
import app.tickle.time.DayClock
import app.tickle.time.TimeSource
import app.tickle.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class TickleApp : Application() {
    val container by lazy { AppContainer(this) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        // Any checklist or reset-hour change made while the app is alive redraws the widgets.
        scope.launch {
            merge(container.repo.changes(), container.settings.resetHour.drop(1))
                .debounce(300)
                .collect { WidgetUpdater.refresh(this@TickleApp) }
        }
    }
}

/** Hand-rolled dependency container; the app is small enough not to need a DI framework. */
class AppContainer(context: Context) {
    val time: TimeSource = TimeSource.System
    val settings = SettingsStore(context)
    val repo = Repository(TickleDb.create(context))

    /** The Tickle day it is right now, honoring the reset hour. */
    suspend fun today(): LocalDate = DayClock.logicalDate(time.now(), settings.resetHour.first())
}

val Context.container: AppContainer get() = (applicationContext as TickleApp).container
