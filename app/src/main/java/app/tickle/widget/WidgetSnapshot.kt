package app.tickle.widget

import app.tickle.AppContainer
import app.tickle.data.DayEntry
import app.tickle.time.DayClock
import app.tickle.time.Highlight
import app.tickle.ui.theme.Accent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime

/** What the widget shows: today's unchecked items and the time to highlight them against. */
data class WidgetSnapshot(
    val date: LocalDate,
    val pending: List<DayEntry>,
    val now: LocalDateTime,
    val resetHour: Int,
    val dark: Boolean = false,
    val accent: Accent = Accent.Pink,
) {
    fun highlight(entry: DayEntry): Highlight = DayClock.highlight(entry.time, entry.done, now, resetHour)

    companion object {
        /** Today's snapshot, re-emitted whenever the day's entries change. */
        @OptIn(ExperimentalCoroutinesApi::class)
        fun observe(app: AppContainer): Flow<WidgetSnapshot> =
            combine(app.settings.resetHour, app.settings.darkTheme, app.settings.accent, ::Triple).flatMapLatest { (hour, dark, accent) ->
                val date = DayClock.logicalDate(app.time.now(), hour)
                flow {
                    app.repo.ensureDay(date)
                    emitAll(
                        app.repo.entries(date).map { entries ->
                            WidgetSnapshot(date, entries.filterNot { it.done }, app.time.now(), hour, dark, accent)
                        },
                    )
                }
            }
    }
}
