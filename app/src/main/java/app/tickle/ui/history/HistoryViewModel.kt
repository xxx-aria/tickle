package app.tickle.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tickle.data.DayEntry
import app.tickle.data.DaySummary
import app.tickle.data.Repository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

data class HistoryState(
    val today: LocalDate,
    val month: YearMonth = YearMonth.from(today),
    val selected: LocalDate = today,
    val summaries: Map<LocalDate, DaySummary> = emptyMap(),
    val entries: List<DayEntry> = emptyList(),
)

interface HistoryActions {
    fun showMonth(month: YearMonth) {}
    fun select(date: LocalDate) {}
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(repo: Repository, private val today: LocalDate) : ViewModel(), HistoryActions {
    private val month = MutableStateFlow(YearMonth.from(today))
    private val selected = MutableStateFlow(today)

    private val summaries = month.flatMapLatest { m ->
        repo.daySummaries(m.atDay(1), m.atEndOfMonth()).map { list -> list.associateBy { it.date } }
    }
    private val entries = selected.flatMapLatest { repo.entries(it) }

    val state: StateFlow<HistoryState> = combine(month, selected, summaries, entries) { m, s, sums, list ->
        HistoryState(today, m, s, sums, list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryState(today))

    override fun showMonth(month: YearMonth) {
        this.month.value = minOf(month, YearMonth.from(today))
    }

    override fun select(date: LocalDate) {
        if (!date.isAfter(today)) selected.value = date
    }
}
