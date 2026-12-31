package app.tickle.data

import androidx.room.Entity
import java.time.LocalDate

/**
 * One item on one day. A row is created for every item when a day is first opened and keeps
 * its own copy of the item's fields, so editing or deleting an item never rewrites past days.
 */
@Entity(tableName = "day_entries", primaryKeys = ["date", "itemId"])
data class DayEntry(
    val date: LocalDate,
    val itemId: Long,
    val title: String,
    val time: Int?,
    val color: Int?,
    val position: Int,
    val done: Boolean = false,
    val note: String? = null,
)

/** How a day went: how many items it had and how many were checked. */
data class DaySummary(val date: LocalDate, val total: Int, val done: Int) {
    val complete get() = total > 0 && done == total
}
