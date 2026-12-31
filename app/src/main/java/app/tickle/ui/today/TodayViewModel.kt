package app.tickle.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tickle.data.DayEntry
import app.tickle.data.ItemDraft
import app.tickle.data.Repository
import app.tickle.time.DayClock
import app.tickle.time.TimeSource
import app.tickle.time.minuteTicks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class TodayState(
    val date: LocalDate? = null,
    val entries: List<DayEntry> = emptyList(),
    /** Current time, refreshed every minute, for time highlighting. */
    val now: LocalDateTime? = null,
    val resetHour: Int = DayClock.DEFAULT_RESET_HOUR,
) {
    val loaded get() = date != null
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(private val repo: Repository, time: TimeSource) : ViewModel(), TodayActions {

    private val ticks = minuteTicks(time).shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    private val day = ticks
        .map { DayClock.logicalDate(it) }
        .distinctUntilChanged()
        .flatMapLatest { date ->
            flow {
                repo.ensureDay(date)
                emitAll(repo.entries(date).map { date to it })
            }
        }

    val state: StateFlow<TodayState> = combine(day, ticks) { (date, entries), now ->
        TodayState(date, entries, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayState())

    override fun toggle(entry: DayEntry) {
        viewModelScope.launch { repo.setDone(entry, !entry.done) }
    }

    override fun setNote(entry: DayEntry, note: String?) {
        viewModelScope.launch { repo.setNote(entry, note) }
    }

    override fun add(draft: ItemDraft) {
        if (draft.title.isNotBlank()) onToday { repo.addItem(draft, it) }
    }

    override fun update(itemId: Long, draft: ItemDraft) {
        if (draft.title.isNotBlank()) onToday { repo.updateItem(itemId, draft, it) }
    }

    override fun delete(itemId: Long) = onToday { repo.deleteItem(itemId, it) }

    override fun reorder(itemIds: List<Long>) = onToday { repo.reorder(itemIds, it) }

    private fun onToday(block: suspend (LocalDate) -> Unit) {
        val date = state.value.date ?: return
        viewModelScope.launch { block(date) }
    }
}
