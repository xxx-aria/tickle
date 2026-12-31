package app.tickle.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tickle.data.Backup
import app.tickle.data.BackupException
import app.tickle.data.BackupFile
import app.tickle.data.SettingsStore
import app.tickle.time.DayClock
import app.tickle.time.TimeSource
import app.tickle.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Feedback { Success, Failure }

data class SettingsState(
    val darkTheme: Boolean = false,
    val accent: Accent = Accent.Pink,
    val resetHour: Int = DayClock.DEFAULT_RESET_HOUR,
    /** A parsed backup waiting for the user to confirm replacing everything. */
    val pendingImport: BackupFile? = null,
    val feedback: Feedback? = null,
)

interface SettingsActions {
    fun setDarkTheme(dark: Boolean) {}
    fun setAccent(accent: Accent) {}
    fun setResetHour(hour: Int) {}
    fun exportTo(uri: Uri) {}
    fun importFrom(uri: Uri) {}
    fun confirmImport() {}
    fun cancelImport() {}
    fun clearFeedback() {}
}

class SettingsViewModel(
    private val settings: SettingsStore,
    private val backup: Backup,
    private val time: TimeSource,
    private val resolver: ContentResolver,
) : ViewModel(), SettingsActions {
    private val pendingImport = MutableStateFlow<BackupFile?>(null)
    private val feedback = MutableStateFlow<Feedback?>(null)

    val state: StateFlow<SettingsState> =
        combine(settings.darkTheme, settings.accent, settings.resetHour, pendingImport, feedback, ::SettingsState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    override fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { settings.setDarkTheme(dark) }
    }

    override fun setAccent(accent: Accent) {
        viewModelScope.launch { settings.setAccent(accent) }
    }

    override fun setResetHour(hour: Int) {
        viewModelScope.launch { settings.setResetHour(Math.floorMod(hour, 24)) }
    }

    override fun exportTo(uri: Uri) = report {
        val json = backup.export(time.now())
        withContext(Dispatchers.IO) {
            val out = resolver.openOutputStream(uri, "wt") ?: throw BackupException("Can't open file")
            out.use { it.write(json.toByteArray()) }
        }
    }

    override fun importFrom(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val text = withContext(Dispatchers.IO) {
                    val input = resolver.openInputStream(uri) ?: throw BackupException("Can't open file")
                    input.use { it.readBytes() }
                        .also { if (it.size > MAX_BACKUP_BYTES) throw BackupException("File too big") }
                        .decodeToString()
                }
                backup.parse(text)
            }.onSuccess { pendingImport.value = it }
                .onFailure { feedback.value = Feedback.Failure }
        }
    }

    override fun confirmImport() {
        val file = pendingImport.value ?: return
        pendingImport.value = null
        report { backup.restore(file) }
    }

    override fun cancelImport() {
        pendingImport.value = null
    }

    override fun clearFeedback() {
        feedback.value = null
    }

    private fun report(block: suspend () -> Unit) {
        viewModelScope.launch {
            feedback.value = if (runCatching { block() }.isSuccess) Feedback.Success else Feedback.Failure
        }
    }

    private companion object {
        const val MAX_BACKUP_BYTES = 20 * 1024 * 1024
    }
}
