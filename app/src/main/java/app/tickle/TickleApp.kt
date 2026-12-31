package app.tickle

import android.app.Application
import android.content.Context
import app.tickle.data.Repository
import app.tickle.data.SettingsStore
import app.tickle.data.TickleDb
import app.tickle.time.DayClock
import app.tickle.time.TimeSource
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class TickleApp : Application() {
    val container by lazy { AppContainer(this) }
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
