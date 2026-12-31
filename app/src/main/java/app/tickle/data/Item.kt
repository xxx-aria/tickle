package app.tickle.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** A checklist item as it is defined today. */
@Entity(tableName = "items")
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** Target time in minutes after midnight, or null for untimed items. */
    val time: Int? = null,
    /** Index into the tag palette, or null for no tag. */
    val color: Int? = null,
    val position: Int = 0,
) {
    fun toEntry(date: LocalDate) = DayEntry(
        date = date,
        itemId = id,
        title = title,
        time = time,
        color = color,
        position = position,
    )
}

/** The editable fields of an item, as entered in the item form. */
data class ItemDraft(
    val title: String,
    val time: Int? = null,
    val color: Int? = null,
)
