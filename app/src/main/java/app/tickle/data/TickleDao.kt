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

    @Query("SELECT COALESCE(MAX(position), -1) FROM items")
    abstract suspend fun maxPosition(): Int

    @Insert
    abstract suspend fun insertItem(item: Item): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertEntries(entries: List<DayEntry>)

    @Query("UPDATE day_entries SET done = :done WHERE date = :date AND itemId = :itemId")
    abstract suspend fun setDone(date: LocalDate, itemId: Long, done: Boolean)

    /** Gives [date] a row for every current item, leaving existing rows untouched. */
    @Transaction
    open suspend fun ensureDay(date: LocalDate) {
        insertEntries(items().map { it.toEntry(date) })
    }

    /** Appends a new item to the end of the list and to [today]. */
    @Transaction
    open suspend fun addItem(title: String, today: LocalDate): Long {
        val item = Item(title = title, position = maxPosition() + 1)
        val id = insertItem(item)
        insertEntries(listOf(item.copy(id = id).toEntry(today)))
        return id
    }
}
