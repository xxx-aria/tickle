package app.tickle.data

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class Repository(db: TickleDb) {
    private val dao = db.dao()

    /** The day's checklist; call [ensureDay] first so every item has a row. */
    fun entries(date: LocalDate): Flow<List<DayEntry>> = dao.entries(date)

    /** Per-day progress between [from] and [to], inclusive. Days never opened are absent. */
    fun daySummaries(from: LocalDate, to: LocalDate): Flow<List<DaySummary>> = dao.daySummaries(from, to)

    suspend fun ensureDay(date: LocalDate) = dao.ensureDay(date)

    suspend fun addItem(draft: ItemDraft, today: LocalDate): Long = dao.addItem(draft.cleaned(), today)

    suspend fun updateItem(itemId: Long, draft: ItemDraft, today: LocalDate) =
        dao.updateItem(itemId, draft.cleaned(), today)

    suspend fun deleteItem(itemId: Long, today: LocalDate) = dao.deleteItem(itemId, today)

    suspend fun reorder(itemIds: List<Long>, today: LocalDate) = dao.reorder(itemIds, today)

    suspend fun setDone(entry: DayEntry, done: Boolean) = dao.setDone(entry.date, entry.itemId, done)

    /** Sets the day's note for an entry; a blank note removes it. */
    suspend fun setNote(entry: DayEntry, note: String?) =
        dao.setNote(entry.date, entry.itemId, note?.trim()?.takeIf { it.isNotEmpty() })
}

private fun ItemDraft.cleaned() = copy(title = title.trim())
