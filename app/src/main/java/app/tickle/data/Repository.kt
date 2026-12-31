package app.tickle.data

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class Repository(db: TickleDb) {
    private val dao = db.dao()

    /** The day's checklist; call [ensureDay] first so every item has a row. */
    fun entries(date: LocalDate): Flow<List<DayEntry>> = dao.entries(date)

    suspend fun ensureDay(date: LocalDate) = dao.ensureDay(date)

    suspend fun addItem(title: String, today: LocalDate): Long = dao.addItem(title.trim(), today)

    suspend fun setDone(entry: DayEntry, done: Boolean) = dao.setDone(entry.date, entry.itemId, done)
}
