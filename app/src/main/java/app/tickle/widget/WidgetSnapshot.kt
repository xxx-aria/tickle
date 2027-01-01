package app.tickle.widget

import app.tickle.AppContainer
import app.tickle.data.DayEntry
import app.tickle.time.DayClock
import app.tickle.time.Highlight
import app.tickle.ui.theme.Accent
import kotlinx.coroutines.flow.first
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
        /** Today's snapshot, making sure the day has its rows first. */
        suspend fun load(app: AppContainer): WidgetSnapshot {
            val hour = app.settings.resetHour.first()
            val now = app.time.now()
            val date = DayClock.logicalDate(now, hour)
            app.repo.ensureDay(date)
            return WidgetSnapshot(
                date = date,
                pending = app.repo.entriesOnce(date).filterNot { it.done },
                now = now,
                resetHour = hour,
                dark = app.settings.darkTheme.first(),
                accent = app.settings.accent.first(),
            )
        }
    }
}
