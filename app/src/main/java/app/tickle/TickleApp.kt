package app.tickle

import android.app.Application
import android.content.Context
import app.tickle.data.Repository
import app.tickle.data.TickleDb
import app.tickle.time.TimeSource

class TickleApp : Application() {
    val container by lazy { AppContainer(this) }
}

/** Hand-rolled dependency container; the app is small enough not to need a DI framework. */
class AppContainer(context: Context) {
    val time: TimeSource = TimeSource.System
    val repo = Repository(TickleDb.create(context))
}

val Context.container: AppContainer get() = (applicationContext as TickleApp).container
