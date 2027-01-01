package app.tickle

import android.app.Application
import android.content.Context
import app.tickle.data.Backup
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
    /** Lives as long as the process; for background work that isn't tied to a screen. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        // Any checklist or settings change made while the app is alive redraws the widgets.
        scope.launch {
            merge(
                container.repo.changes(),
                container.settings.resetHour.drop(1),
                container.settings.darkTheme.drop(1),
                container.settings.accent.drop(1),
            )
                .debounce(300)
                .collect { WidgetUpdater.refresh(this@TickleApp) }
        }
    }
}

/** Hand-rolled dependency container; the app is small enough not to need a DI framework. */
class AppContainer(context: Context) {
    val time: TimeSource = TimeSource.System
    val settings = SettingsStore(context)
    private val db = TickleDb.create(context)
    val repo = Repository(db)
    val backup = Backup(db, settings)

    /** The Tickle day it is right now, honoring the reset hour. */
    suspend fun today(): LocalDate = DayClock.logicalDate(time.now(), settings.resetHour.first())
}

val Context.tickleApp: TickleApp get() = applicationContext as TickleApp

val Context.container: AppContainer get() = tickleApp.container
