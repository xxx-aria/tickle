package app.tickle.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Checks that upgrading keeps everything already on the phone. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), TickleDb::class.java)

    @Test
    fun version1To2KeepsItemsHistoryAndNotes() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL("INSERT INTO items (id, title, time, color, position) VALUES (1, 'Brush teeth', 480, 2, 0)")
            db.execSQL(
                "INSERT INTO day_entries (date, itemId, title, time, color, position, done, note) " +
                    "VALUES ('2026-12-31', 1, 'Brush teeth', 480, 2, 0, 1, 'yay')",
            )
        }

        helper.runMigrationsAndValidate(DB, 2, true).use { db ->
            db.query("SELECT title, time, color, position, onlyDate FROM items").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Brush teeth", c.getString(0))
                assertEquals(480, c.getInt(1))
                assertEquals(2, c.getInt(2))
                assertEquals(0, c.getInt(3))
                assertTrue("existing items keep repeating", c.isNull(4))
            }
            db.query("SELECT date, done, note FROM day_entries").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("2026-12-31", c.getString(0))
                assertEquals(1, c.getInt(1))
                assertEquals("yay", c.getString(2))
            }
        }
    }

    private companion object {
        const val DB = "migration-test"
    }
}
