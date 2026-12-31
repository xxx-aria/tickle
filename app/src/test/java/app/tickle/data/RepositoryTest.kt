package app.tickle.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RepositoryTest {
    private lateinit var db: TickleDb
    private lateinit var repo: Repository
    private val day1 = LocalDate.of(2026, 12, 30)
    private val day2 = day1.plusDays(1)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TickleDb::class.java)
            .allowMainThreadQueries()
            .build()
        repo = Repository(db)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun entries(date: LocalDate) = repo.entries(date).first()

    @Test
    fun addedItemsAppearTodayInOrderAndUnchecked() = runTest {
        repo.addItem("  Brush teeth ", day1)
        repo.addItem("100 crunches", day1)

        val today = entries(day1)
        assertEquals(listOf("Brush teeth", "100 crunches"), today.map { it.title })
        assertTrue(today.none { it.done })
    }

    @Test
    fun newDayStartsWithEveryItemUnchecked() = runTest {
        repo.addItem("Brush teeth", day1)
        repo.addItem("100 crunches", day1)
        repo.setDone(entries(day1).first(), true)

        repo.ensureDay(day2)

        assertEquals(listOf(true, false), entries(day1).map { it.done })
        assertEquals(listOf(false, false), entries(day2).map { it.done })
    }

    @Test
    fun ensureDayKeepsExistingProgress() = runTest {
        repo.addItem("Brush teeth", day1)
        repo.setDone(entries(day1).single(), true)

        repo.ensureDay(day1)

        assertTrue(entries(day1).single().done)
    }

    @Test
    fun uncheckingRestoresItem() = runTest {
        repo.addItem("Brush teeth", day1)
        repo.setDone(entries(day1).single(), true)
        repo.setDone(entries(day1).single(), false)

        assertFalse(entries(day1).single().done)
    }
}
