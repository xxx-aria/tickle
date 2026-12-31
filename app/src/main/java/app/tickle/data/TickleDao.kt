package app.tickle.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
abstract class TickleDao {
    @Query("SELECT * FROM items ORDER BY position, id")
    abstract suspend fun items(): List<Item>

    @Query("SELECT * FROM day_entries WHERE date = :date ORDER BY position, itemId")
    abstract fun entries(date: LocalDate): Flow<List<DayEntry>>

    @Query("SELECT * FROM day_entries WHERE date = :date ORDER BY position, itemId")
    abstract suspend fun entriesOnce(date: LocalDate): List<DayEntry>

    @Query(
        "SELECT date, COUNT(*) AS total, SUM(done) AS done FROM day_entries " +
            "WHERE date BETWEEN :from AND :to GROUP BY date"
    )
    abstract fun daySummaries(from: LocalDate, to: LocalDate): Flow<List<DaySummary>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM items")
    abstract suspend fun maxPosition(): Int

    @Insert
    abstract suspend fun insertItem(item: Item): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertEntries(entries: List<DayEntry>)

    @Query("UPDATE day_entries SET done = :done WHERE date = :date AND itemId = :itemId")
    abstract suspend fun setDone(date: LocalDate, itemId: Long, done: Boolean)

    @Query("UPDATE day_entries SET note = :note WHERE date = :date AND itemId = :itemId")
    abstract suspend fun setNote(date: LocalDate, itemId: Long, note: String?)

    @Query("UPDATE items SET title = :title, time = :time, color = :color WHERE id = :id")
    protected abstract suspend fun updateItemFields(id: Long, title: String, time: Int?, color: Int?)

    @Query(
        "UPDATE day_entries SET title = :title, time = :time, color = :color " +
            "WHERE date = :date AND itemId = :id"
    )
    protected abstract suspend fun updateEntryFields(date: LocalDate, id: Long, title: String, time: Int?, color: Int?)

    @Query("DELETE FROM items WHERE id = :id")
    protected abstract suspend fun deleteItemRow(id: Long)

    @Query("DELETE FROM day_entries WHERE date = :date AND itemId = :id")
    protected abstract suspend fun deleteEntry(date: LocalDate, id: Long)

    @Query("UPDATE items SET position = :position WHERE id = :id")
    protected abstract suspend fun setItemPosition(id: Long, position: Int)

    @Query("UPDATE day_entries SET position = :position WHERE date = :date AND itemId = :id")
    protected abstract suspend fun setEntryPosition(date: LocalDate, id: Long, position: Int)

    @Query("SELECT * FROM items ORDER BY id")
    abstract suspend fun allItems(): List<Item>

    @Query("SELECT * FROM day_entries ORDER BY date, position")
    abstract suspend fun allEntries(): List<DayEntry>

    @Query("DELETE FROM items")
    protected abstract suspend fun clearItems()

    @Query("DELETE FROM day_entries")
    protected abstract suspend fun clearEntries()

    @Insert
    protected abstract suspend fun insertItems(items: List<Item>)

    /** Swaps everything for the given data, as one step. */
    @Transaction
    open suspend fun replaceAll(items: List<Item>, entries: List<DayEntry>) {
        clearEntries()
        clearItems()
        insertItems(items)
        insertEntries(entries)
    }

    /** Gives [date] a row for every current item, leaving existing rows untouched. */
    @Transaction
    open suspend fun ensureDay(date: LocalDate) {
        insertEntries(items().map { it.toEntry(date) })
    }

    /** Appends a new item to the end of the list and to [today]. */
    @Transaction
    open suspend fun addItem(draft: ItemDraft, today: LocalDate): Long {
        val item = Item(title = draft.title, time = draft.time, color = draft.color, position = maxPosition() + 1)
        val id = insertItem(item)
        insertEntries(listOf(item.copy(id = id).toEntry(today)))
        return id
    }

    /** Changes an item and today's copy of it; earlier days keep their own copies. */
    @Transaction
    open suspend fun updateItem(id: Long, draft: ItemDraft, today: LocalDate) {
        updateItemFields(id, draft.title, draft.time, draft.color)
        updateEntryFields(today, id, draft.title, draft.time, draft.color)
    }

    /** Removes an item from the list and from [today]; earlier days still show it. */
    @Transaction
    open suspend fun deleteItem(id: Long, today: LocalDate) {
        deleteItemRow(id)
        deleteEntry(today, id)
    }

    /** Stores a new order for the list and for [today]. */
    @Transaction
    open suspend fun reorder(ids: List<Long>, today: LocalDate) {
        ids.forEachIndexed { position, id ->
            setItemPosition(id, position)
            setEntryPosition(today, id, position)
        }
    }
}
