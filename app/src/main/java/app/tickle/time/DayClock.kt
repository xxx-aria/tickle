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
}
