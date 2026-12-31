package app.tickle.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.tickle.time.DayClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

/** Small user preferences, kept apart from the checklist data. */
class SettingsStore(context: Context) {
    private val store = context.dataStore

    /** Hour (0–23) at which a new Tickle day starts. */
    val resetHour: Flow<Int> = store.data
        .map { it[RESET_HOUR] ?: DayClock.DEFAULT_RESET_HOUR }
        .distinctUntilChanged()

    suspend fun setResetHour(hour: Int) {
        store.edit { it[RESET_HOUR] = hour.coerceIn(0, 23) }
    }

    private companion object {
        val RESET_HOUR = intPreferencesKey("reset_hour")
    }
}
