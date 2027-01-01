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
        repo.addItem(ItemDraft("  Brush teeth "), day1)
        repo.addItem(ItemDraft("100 crunches"), day1)

        val today = entries(day1)
        assertEquals(listOf("Brush teeth", "100 crunches"), today.map { it.title })
        assertTrue(today.none { it.done })
    }

    @Test
    fun newDayStartsWithEveryItemUnchecked() = runTest {
        repo.addItem(ItemDraft("Brush teeth"), day1)
        repo.addItem(ItemDraft("100 crunches"), day1)
        repo.setDone(entries(day1).first(), true)

        repo.ensureDay(day2)

        assertEquals(listOf(true, false), entries(day1).map { it.done })
        assertEquals(listOf(false, false), entries(day2).map { it.done })
    }

    @Test
    fun ensureDayKeepsExistingProgress() = runTest {
        repo.addItem(ItemDraft("Brush teeth"), day1)
        repo.setDone(entries(day1).single(), true)

        repo.ensureDay(day1)

        assertTrue(entries(day1).single().done)
    }

    @Test
    fun uncheckingRestoresItem() = runTest {
        repo.addItem(ItemDraft("Brush teeth"), day1)
        repo.setDone(entries(day1).single(), true)
        repo.setDone(entries(day1).single(), false)

        assertFalse(entries(day1).single().done)
    }

    @Test
    fun timeAndColorAreStored() = runTest {
        repo.addItem(ItemDraft("Vitamins", time = 8 * 60, color = 2), day1)

        val entry = entries(day1).single()
        assertEquals(480, entry.time)
        assertEquals(2, entry.color)
    }

    @Test
    fun editingChangesTodayButNotPastDays() = runTest {
        val id = repo.addItem(ItemDraft("Brush teeth"), day1)
        repo.setDone(entries(day1).single(), true)
        repo.ensureDay(day2)

        repo.updateItem(id, ItemDraft("Floss", time = 21 * 60, color = 1), day2)

        assertEquals(DayEntry(day1, id, "Brush teeth", null, null, 0, done = true), entries(day1).single())
        val today = entries(day2).single()
        assertEquals("Floss", today.title)
        assertEquals(21 * 60, today.time)
        assertEquals(1, today.color)
    }

    @Test
    fun editingKeepsTodaysProgress() = runTest {
        val id = repo.addItem(ItemDraft("Brush teeth"), day1)
        repo.setDone(entries(day1).single(), true)

        repo.updateItem(id, ItemDraft("Floss"), day1)

        assertTrue(entries(day1).single().done)
    }

    @Test
    fun deletingRemovesItemFromTodayAndFutureButKeepsHistory() = runTest {
        val id = repo.addItem(ItemDraft("Brush teeth"), day1)
        repo.addItem(ItemDraft("100 crunches"), day1)
        repo.setDone(entries(day1).first(), true)
        repo.ensureDay(day2)

        repo.deleteItem(id, day2)
        repo.ensureDay(day2.plusDays(1))

        assertEquals(listOf("Brush teeth", "100 crunches"), entries(day1).map { it.title })
        assertTrue(entries(day1).first().done)
        assertEquals(listOf("100 crunches"), entries(day2).map { it.title })
        assertEquals(listOf("100 crunches"), entries(day2.plusDays(1)).map { it.title })
    }

    @Test
    fun reorderingChangesTodayAndFutureButNotPastDays() = runTest {
        val a = repo.addItem(ItemDraft("A"), day1)
        val b = repo.addItem(ItemDraft("B"), day1)
        val c = repo.addItem(ItemDraft("C"), day1)
        repo.ensureDay(day2)

        repo.reorder(listOf(c, a, b), day2)
        repo.ensureDay(day2.plusDays(1))

        assertEquals(listOf("A", "B", "C"), entries(day1).map { it.title })
        assertEquals(listOf("C", "A", "B"), entries(day2).map { it.title })
        assertEquals(listOf("C", "A", "B"), entries(day2.plusDays(1)).map { it.title })
    }

    @Test
    fun newItemGoesToTheEndAfterReorder() = runTest {
        val a = repo.addItem(ItemDraft("A"), day1)
        val b = repo.addItem(ItemDraft("B"), day1)
        repo.reorder(listOf(b, a), day1)

        repo.addItem(ItemDraft("C"), day1)

        assertEquals(listOf("B", "A", "C"), entries(day1).map { it.title })
    }

    @Test
    fun notesBelongToOneDay() = runTest {
        repo.addItem(ItemDraft("100 crunches"), day1)
        repo.setNote(entries(day1).single(), "  did 120 ")
        repo.ensureDay(day2)

        assertEquals("did 120", entries(day1).single().note)
        assertEquals(null, entries(day2).single().note)
    }

    @Test
    fun blankNoteRemovesIt() = runTest {
        repo.addItem(ItemDraft("100 crunches"), day1)
        repo.setNote(entries(day1).single(), "did 120")
        repo.setNote(entries(day1).single(), "   ")

        assertEquals(null, entries(day1).single().note)
    }

    @Test
    fun editingItemKeepsTodaysNote() = runTest {
        val id = repo.addItem(ItemDraft("100 crunches"), day1)
        repo.setNote(entries(day1).single(), "did 120")

        repo.updateItem(id, ItemDraft("120 crunches"), day1)

        assertEquals("did 120", entries(day1).single().note)
    }

    @Test
    fun daySummariesCountDoneItemsPerDay() = runTest {
        repo.addItem(ItemDraft("A"), day1)
        repo.addItem(ItemDraft("B"), day1)
        entries(day1).forEach { repo.setDone(it, true) }
        repo.ensureDay(day2)
        repo.setDone(entries(day2).first(), true)

        val summaries = repo.daySummaries(day1, day2.plusDays(5)).first()

        assertEquals(listOf(DaySummary(day1, 2, 2), DaySummary(day2, 2, 1)), summaries)
        assertTrue(summaries[0].complete)
        assertFalse(summaries[1].complete)
    }

    @Test
    fun oneTimeItemOnlyAppearsToday() = runTest {
        repo.addItem(ItemDraft("Brush teeth"), day1)
        val id = repo.addItem(ItemDraft("Call the bank", repeats = false), day1)
        repo.setDone(day1, id, true)

        repo.ensureDay(day2)

        assertEquals(listOf("Brush teeth", "Call the bank"), entries(day1).map { it.title })
        assertTrue(entries(day1).last().done)
        assertEquals(listOf("Brush teeth"), entries(day2).map { it.title })
        assertEquals(emptySet<Long>(), repo.oneTimeItemIds().first())
    }

    @Test
    fun oneTimeItemIsMarkedUntilItsDayEnds() = runTest {
        val id = repo.addItem(ItemDraft("Call the bank", repeats = false), day1)
        repo.ensureDay(day1)

        assertEquals(setOf(id), repo.oneTimeItemIds().first())
        assertEquals(listOf("Call the bank"), entries(day1).map { it.title })
    }

    @Test
    fun turningAnItemOneTimeDropsItFromLaterDays() = runTest {
        val id = repo.addItem(ItemDraft("Brush teeth"), day1)
        repo.ensureDay(day2)

        repo.updateItem(id, ItemDraft("Brush teeth", repeats = false), day2)
        repo.ensureDay(day2.plusDays(1))

        assertEquals(1, entries(day1).size)
        assertEquals(1, entries(day2).size)
        assertTrue(entries(day2.plusDays(1)).isEmpty())
    }

    @Test
    fun turningAOneTimeItemIntoARepeatingOneKeepsIt() = runTest {
        val id = repo.addItem(ItemDraft("Stretch", repeats = false), day1)

        repo.updateItem(id, ItemDraft("Stretch", repeats = true), day1)
        repo.ensureDay(day2)

        assertEquals(listOf("Stretch"), entries(day2).map { it.title })
        assertEquals(emptySet<Long>(), repo.oneTimeItemIds().first())
    }

    @Test
    fun plannedItemAppearsOnItsDayOnly() = runTest {
        val day3 = day2.plusDays(1)
        repo.addItem(ItemDraft("Brush teeth"), day1)
        repo.planItem(ItemDraft(" Dentist ", time = 10 * 60), day3)

        assertTrue("nothing is written ahead of time", entries(day3).isEmpty())
        listOf(day1, day2, day3, day3.plusDays(1)).forEach { repo.ensureDay(it) }

        assertEquals(listOf("Brush teeth"), entries(day1).map { it.title })
        assertEquals(listOf("Brush teeth"), entries(day2).map { it.title })
        assertEquals(listOf("Brush teeth", "Dentist"), entries(day3).map { it.title })
        assertEquals(listOf("Brush teeth"), entries(day3.plusDays(1)).map { it.title })
    }

    @Test
    fun planShowsRepeatingItemsAndThatDaysOwn() = runTest {
        val day3 = day2.plusDays(1)
        repo.addItem(ItemDraft("Brush teeth"), day1)
        repo.addItem(ItemDraft("Only today", repeats = false), day1)
        repo.planItem(ItemDraft("Dentist"), day3)

        assertEquals(listOf("Brush teeth"), repo.plan(day2).first().map { it.title })
        assertEquals(listOf("Brush teeth", "Dentist"), repo.plan(day3).first().map { it.title })
        assertEquals(setOf(day3), repo.plannedDates(day2, day3.plusDays(5)).first())
    }

    @Test
    fun plannedItemsCanBeEditedAndDeletedAhead() = runTest {
        val dentist = repo.planItem(ItemDraft("Dentist"), day2)
        val parcel = repo.planItem(ItemDraft("Parcel"), day2)

        repo.updatePlannedItem(dentist, ItemDraft("Dentist, 2nd floor", time = 600), day2)
        repo.deleteItem(parcel, day2)
        repo.ensureDay(day1)
        repo.ensureDay(day2)

        assertTrue(entries(day1).isEmpty())
        assertEquals("Dentist, 2nd floor", entries(day2).single().title)
        assertEquals(600, entries(day2).single().time)
    }

    @Test
    fun planForADayThatWasNeverOpenedStaysInHistory() = runTest {
        repo.planItem(ItemDraft("Dentist"), day1)

        repo.ensureDay(day2)

        assertEquals(listOf("Dentist"), entries(day1).map { it.title })
        assertFalse(entries(day1).single().done)
        assertTrue(entries(day2).isEmpty())
    }
}
