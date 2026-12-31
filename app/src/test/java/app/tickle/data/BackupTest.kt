package app.tickle.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.ui.theme.Accent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class BackupTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val settings = SettingsStore(context)
    private lateinit var source: TickleDb
    private lateinit var target: TickleDb
    private val day1 = LocalDate.of(2026, 12, 30)
    private val day2 = day1.plusDays(1)

    private fun memoryDb() = Room.inMemoryDatabaseBuilder(context, TickleDb::class.java).allowMainThreadQueries().build()

    @Before
    fun setUp() {
        source = memoryDb()
        target = memoryDb()
    }

    @After
    fun tearDown() {
        source.close()
        target.close()
    }

    @Test
    fun roundTripRestoresItemsHistoryNotesAndSettings() = runTest {
        val repo = Repository(source)
        val a = repo.addItem(ItemDraft("100 crunches", color = 3), day1)
        repo.addItem(ItemDraft("Vitamins", time = 8 * 60), day1)
        repo.addItem(ItemDraft("Call the bank", repeats = false), day2)
        repo.setDone(day1, a, true)
        repo.setNote(repo.entriesOnce(day1).first(), "did 120")
        repo.ensureDay(day2)
        repo.updateItem(a, ItemDraft("120 crunches", color = 3), day2)
        settings.setResetHour(4)
        settings.setDarkTheme(true)
        settings.setAccent(Accent.Green)

        val json = Backup(source, settings).export(LocalDateTime.of(2026, 12, 31, 9, 0))
        settings.setResetHour(5)
        settings.setDarkTheme(false)
        settings.setAccent(Accent.Pink)
        val restore = Backup(target, settings)
        restore.restore(restore.parse(json))

        assertEquals(source.dao().allItems(), target.dao().allItems())
        assertEquals(source.dao().allEntries(), target.dao().allEntries())
        assertEquals("did 120", Repository(target).entriesOnce(day1).first().note)
        assertEquals("100 crunches", Repository(target).entriesOnce(day1).first().title)
        assertEquals(4, settings.resetHour.first())
        assertTrue(settings.darkTheme.first())
        assertEquals(Accent.Green, settings.accent.first())
    }

    @Test
    fun olderBackupsWithoutAccentStillLoad() = runTest {
        val file = Backup(target, settings).parse(
            """{"app":"tickle","version":1,"exportedAt":"x","settings":{"resetHour":5,"darkTheme":false},"items":[],"entries":[]}""",
        )
        assertEquals("Pink", file.settings.accent)
    }

    @Test
    fun restoreReplacesExistingData() = runTest {
        Repository(source).addItem(ItemDraft("Brush teeth"), day1)
        val json = Backup(source, settings).export(LocalDateTime.of(2026, 12, 31, 9, 0))
        Repository(target).addItem(ItemDraft("Old item"), day2)
        Repository(target).addItem(ItemDraft("Another old item"), day2)

        val restore = Backup(target, settings)
        restore.restore(restore.parse(json))

        assertEquals(listOf("Brush teeth"), target.dao().allItems().map { it.title })
        assertEquals(listOf(day1), target.dao().allEntries().map { it.date })
    }

    @Test
    fun rejectsFilesThatAreNotTickleBackups() {
        val backup = Backup(target, settings)
        assertThrows(BackupException::class.java) { backup.parse("hello") }
        assertThrows(BackupException::class.java) { backup.parse("""{"app":"other","exportedAt":"x","settings":{"resetHour":5,"darkTheme":false},"items":[],"entries":[]}""") }
        assertThrows(BackupException::class.java) { backup.parse("""{"app":"tickle","version":99,"exportedAt":"x","settings":{"resetHour":5,"darkTheme":false},"items":[],"entries":[]}""") }
    }
}
