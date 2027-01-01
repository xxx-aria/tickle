package app.tickle.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class Repository(private val db: TickleDb) {
    private val dao = db.dao()

    /** Emits whenever the checklist data changes, e.g. to refresh widgets. */
    fun changes(): Flow<Set<String>> =
        db.invalidationTracker.createFlow("items", "day_entries", emitInitialState = false)

    /** The day's checklist; call [ensureDay] first so every item has a row. */
    fun entries(date: LocalDate): Flow<List<DayEntry>> = dao.entries(date)

    /** Per-day progress between [from] and [to], inclusive. Days never opened are absent. */
    fun daySummaries(from: LocalDate, to: LocalDate): Flow<List<DaySummary>> = dao.daySummaries(from, to)

    /** What a day still to come will look like: repeating items plus that day's one-time ones. */
    fun plan(date: LocalDate): Flow<List<Item>> = dao.plan(date)

    /** Days between [from] and [to], inclusive, that have one-time items of their own. */
    fun plannedDates(from: LocalDate, to: LocalDate): Flow<Set<LocalDate>> =
        dao.plannedDates(from, to).map { it.toSet() }

    /** Ids of one-time items, which only belong to the day they were made for. */
    fun oneTimeItemIds(): Flow<Set<Long>> = dao.oneTimeItemIds().map { it.toSet() }

    suspend fun entriesOnce(date: LocalDate): List<DayEntry> = dao.entriesOnce(date)

    suspend fun ensureDay(today: LocalDate) = dao.ensureDay(today)

    suspend fun addItem(draft: ItemDraft, today: LocalDate): Long = dao.addItem(draft.cleaned(), today)

    suspend fun updateItem(itemId: Long, draft: ItemDraft, today: LocalDate) =
        dao.updateItem(itemId, draft.cleaned(), today)

    /** Adds a one-time item for [date], a day still to come. */
    suspend fun planItem(draft: ItemDraft, date: LocalDate): Long = dao.planItem(draft.cleaned(), date)

    /** Changes a one-time item planned for [date]. */
    suspend fun updatePlannedItem(itemId: Long, draft: ItemDraft, date: LocalDate) =
        dao.updateItem(itemId, draft.cleaned().copy(repeats = false), date)

    suspend fun deleteItem(itemId: Long, today: LocalDate) = dao.deleteItem(itemId, today)

    suspend fun reorder(itemIds: List<Long>, today: LocalDate) = dao.reorder(itemIds, today)

    suspend fun setDone(entry: DayEntry, done: Boolean) = setDone(entry.date, entry.itemId, done)

    suspend fun setDone(date: LocalDate, itemId: Long, done: Boolean) = dao.setDone(date, itemId, done)

    /** Sets the day's note for an entry; a blank note removes it. */
    suspend fun setNote(entry: DayEntry, note: String?) =
        dao.setNote(entry.date, entry.itemId, note?.trim()?.takeIf { it.isNotEmpty() })
}

private fun ItemDraft.cleaned() = copy(title = title.trim())
