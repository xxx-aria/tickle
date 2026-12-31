package app.tickle.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.tickle.time.DayClock
import app.tickle.ui.theme.Accent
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

    val darkTheme: Flow<Boolean> = store.data
        .map { it[DARK_THEME] ?: false }
        .distinctUntilChanged()

    val accent: Flow<Accent> = store.data
        .map { prefs -> Accent.entries.firstOrNull { it.name == prefs[ACCENT] } ?: Accent.Pink }
        .distinctUntilChanged()

    suspend fun setResetHour(hour: Int) {
        store.edit { it[RESET_HOUR] = hour.coerceIn(0, 23) }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        store.edit { it[DARK_THEME] = dark }
    }

    suspend fun setAccent(accent: Accent) {
        store.edit { it[ACCENT] = accent.name }
    }

    private companion object {
        val RESET_HOUR = intPreferencesKey("reset_hour")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ACCENT = stringPreferencesKey("accent")
    }
}
