package app.tickle.time

import java.time.LocalDate
import java.time.LocalDateTime

/** Source of the current local time; swapped for a fixed one in tests. */
fun interface TimeSource {
    fun now(): LocalDateTime

    companion object {
        /** Reads the device clock in the current default time zone on every call. */
        val System = TimeSource { LocalDateTime.now() }
    }
}

/**
 * A Tickle "day" runs from the reset hour to the reset hour of the next calendar day,
 * so anything done after midnight but before the reset still counts for the previous day.
 */
object DayClock {
    const val DEFAULT_RESET_HOUR = 5

    /** The checklist day that [now] belongs to. */
    fun logicalDate(now: LocalDateTime, resetHour: Int = DEFAULT_RESET_HOUR): LocalDate =
        now.minusHours(resetHour.toLong()).toLocalDate()

    /** The moment the day containing [now] ends. */
    fun nextReset(now: LocalDateTime, resetHour: Int = DEFAULT_RESET_HOUR): LocalDateTime =
        logicalDate(now, resetHour).plusDays(1).atTime(resetHour, 0)

    /** Minutes before and after an item's time during which it is highlighted. */
    const val WINDOW_MINUTES = 30

    /**
     * How an item with target [time] (minutes after midnight) should look at [now]: highlighted
     * from 30 minutes before to 30 minutes after, and missed once that window has passed unchecked.
     * Times are compared within the Tickle day, so 00:30 comes after 23:00 with a 05:00 reset.
     */
    fun highlight(time: Int?, done: Boolean, now: LocalDateTime, resetHour: Int = DEFAULT_RESET_HOUR): Highlight {
        if (time == null || done) return Highlight.None
        val target = minutesIntoDay(time, resetHour)
        val current = minutesIntoDay(now.hour * 60 + now.minute, resetHour)
        return when {
            current < target - WINDOW_MINUTES -> Highlight.None
            current <= target + WINDOW_MINUTES -> Highlight.Now
            else -> Highlight.Missed
        }
    }

    /**
     * The next moment after [now] when something on screen changes by itself: a highlight
     * window of one of [times] opening or closing, or the day resetting.
     */
    fun nextChange(times: List<Int>, now: LocalDateTime, resetHour: Int = DEFAULT_RESET_HOUR): LocalDateTime {
        val reset = nextReset(now, resetHour)
        val dayStart = reset.minusDays(1)
        return times
            .flatMap { time ->
                val offset = minutesIntoDay(time, resetHour)
                listOf(offset - WINDOW_MINUTES, offset + WINDOW_MINUTES + 1)
            }
            .map { dayStart.plusMinutes(it.toLong()) }
            .filter { it.isAfter(now) && it.isBefore(reset) }
            .fold(reset) { earliest, t -> minOf(earliest, t) }
    }

    private fun minutesIntoDay(minuteOfDay: Int, resetHour: Int): Int =
        Math.floorMod(minuteOfDay - resetHour * 60, 24 * 60)
}

enum class Highlight { None, Now, Missed }
