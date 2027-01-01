package app.tickle.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tickle.data.DayEntry
import app.tickle.data.DaySummary
import app.tickle.data.Item
import app.tickle.data.ItemDraft
import app.tickle.data.Repository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class HistoryState(
    val today: LocalDate,
    val month: YearMonth = YearMonth.from(today),
    val selected: LocalDate = today,
    val summaries: Map<LocalDate, DaySummary> = emptyMap(),
    /** Coming days of the shown month that have one-time items of their own. */
    val plannedDates: Set<LocalDate> = emptySet(),
    /** What happened on the selected day, if it is today or earlier. */
    val entries: List<DayEntry> = emptyList(),
    /** What the selected day will look like, if it is still to come. */
    val plan: List<Item> = emptyList(),
) {
    val planning get() = selected.isAfter(today)
}

interface HistoryActions {
    fun showMonth(month: YearMonth) {}
    fun select(date: LocalDate) {}

    /** Adds a one-time item to the selected coming day; the next two change and remove one. */
    fun addPlanned(draft: ItemDraft) {}
    fun updatePlanned(itemId: Long, draft: ItemDraft) {}
    fun deletePlanned(itemId: Long) {}
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(private val repo: Repository, private val today: LocalDate) : ViewModel(), HistoryActions {
    private val month = MutableStateFlow(YearMonth.from(today))
    private val selected = MutableStateFlow(today)

    private val calendar = month.flatMapLatest { m ->
        combine(
            repo.daySummaries(m.atDay(1), m.atEndOfMonth()),
            repo.plannedDates(maxOf(m.atDay(1), today.plusDays(1)), m.atEndOfMonth()),
        ) { summaries, planned ->
            HistoryState(today, m, summaries = summaries.associateBy { it.date }, plannedDates = planned)
        }
    }

    // Carries its own date, so one day's items never flash under another day's name.
    private val day = selected.flatMapLatest { date ->
        if (date.isAfter(today)) {
            repo.plan(date).map { Day(date, plan = it) }
        } else {
            repo.entries(date).map { Day(date, entries = it) }
        }
    }

    val state: StateFlow<HistoryState> = combine(calendar, day) { calendar, day ->
        calendar.copy(selected = day.date, entries = day.entries, plan = day.plan)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryState(today))

    override fun showMonth(month: YearMonth) {
        this.month.value = month
    }

    override fun select(date: LocalDate) {
        selected.value = date
    }

    override fun addPlanned(draft: ItemDraft) {
        if (draft.title.isNotBlank()) onPlannedDay { repo.planItem(draft, it) }
    }

    override fun updatePlanned(itemId: Long, draft: ItemDraft) {
        if (draft.title.isNotBlank()) onPlannedDay { repo.updatePlannedItem(itemId, draft, it) }
    }

    override fun deletePlanned(itemId: Long) = onPlannedDay { repo.deleteItem(itemId, it) }

    /** Past days are history: only days still to come can be changed from here. */
    private fun onPlannedDay(block: suspend (LocalDate) -> Unit) {
        val date = selected.value
        if (date.isAfter(today)) viewModelScope.launch { block(date) }
    }

    private data class Day(
        val date: LocalDate,
        val entries: List<DayEntry> = emptyList(),
        val plan: List<Item> = emptyList(),
    )
}
