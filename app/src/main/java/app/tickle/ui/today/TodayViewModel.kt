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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TodayState(
    val date: LocalDate? = null,
    val entries: List<DayEntry> = emptyList(),
) {
    val loaded get() = date != null
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(private val repo: Repository, time: TimeSource) : ViewModel() {

    val state: StateFlow<TodayState> = minuteTicks(time)
        .map { DayClock.logicalDate(it) }
        .distinctUntilChanged()
        .flatMapLatest { date ->
            flow {
                repo.ensureDay(date)
                emitAll(repo.entries(date).map { TodayState(date, it) })
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayState())

    fun toggle(entry: DayEntry) {
        viewModelScope.launch { repo.setDone(entry, !entry.done) }
    }

    fun add(title: String) {
        val date = state.value.date ?: return
        if (title.isBlank()) return
        viewModelScope.launch { repo.addItem(ItemDraft(title), date) }
    }
}
