package app.tickle.data

import app.tickle.ui.theme.Accent
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalDateTime

/** Everything Tickle stores, as one JSON document. */
@Serializable
data class BackupFile(
    val app: String = APP,
    val version: Int = VERSION,
    val exportedAt: String,
    val settings: Settings,
    val items: List<BackupItem>,
    val entries: List<BackupEntry>,
) {
    @Serializable
    data class Settings(val resetHour: Int, val darkTheme: Boolean, val accent: String = "Pink")

    companion object {
        const val APP = "tickle"
        const val VERSION = 1
    }
}

@Serializable
data class BackupItem(
    val id: Long,
    val title: String,
    val time: Int? = null,
    val color: Int? = null,
    val position: Int,
    /** Only for one-time items: the day they belong to. */
    val onlyDate: String? = null,
)

@Serializable
data class BackupEntry(
    val date: String,
    val itemId: Long,
    val title: String,
    val time: Int? = null,
    val color: Int? = null,
    val position: Int,
    val done: Boolean = false,
    val note: String? = null,
)

class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Exports all data to JSON and restores it, replacing what is there. */
class Backup(db: TickleDb, private val settings: SettingsStore) {
    private val dao = db.dao()
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun export(now: LocalDateTime): String {
        val file = BackupFile(
            exportedAt = now.withNano(0).toString(),
            settings = BackupFile.Settings(
                resetHour = settings.resetHour.first(),
                darkTheme = settings.darkTheme.first(),
                accent = settings.accent.first().name,
            ),
            items = dao.allItems().map {
                BackupItem(it.id, it.title, it.time, it.color, it.position, it.onlyDate?.toString())
            },
            entries = dao.allEntries().map {
                BackupEntry(it.date.toString(), it.itemId, it.title, it.time, it.color, it.position, it.done, it.note)
            },
        )
        return json.encodeToString(BackupFile.serializer(), file)
    }

    /** Parses and checks a backup without changing anything; throws [BackupException] if unusable. */
    fun parse(text: String): BackupFile {
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: Exception) {
            throw BackupException("Not a Tickle backup", e)
        }
        if (file.app != BackupFile.APP) throw BackupException("Not a Tickle backup")
        if (file.version > BackupFile.VERSION) throw BackupException("Backup is from a newer Tickle")
        return file
    }

    suspend fun restore(file: BackupFile) {
        val (items, entries) = try {
            file.items.map {
                Item(it.id, it.title, it.time, it.color, it.position, it.onlyDate?.let(LocalDate::parse))
            } to file.entries.map {
                DayEntry(LocalDate.parse(it.date), it.itemId, it.title, it.time, it.color, it.position, it.done, it.note)
            }
        } catch (e: Exception) {
            throw BackupException("Broken dates in backup", e)
        }
        dao.replaceAll(items, entries)
        settings.setResetHour(file.settings.resetHour)
        settings.setDarkTheme(file.settings.darkTheme)
        settings.setAccent(Accent.entries.firstOrNull { it.name == file.settings.accent } ?: Accent.Pink)
    }
}
