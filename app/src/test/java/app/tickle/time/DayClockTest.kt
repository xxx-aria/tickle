package app.tickle.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DayClockTest {
    private val dec31 = LocalDate.of(2026, 12, 31)

    @Test
    fun afterMidnightBeforeResetCountsForPreviousDay() {
        assertEquals(dec31, DayClock.logicalDate(LocalDateTime.of(2027, 1, 1, 1, 30), resetHour = 5))
        assertEquals(dec31, DayClock.logicalDate(LocalDateTime.of(2027, 1, 1, 4, 59), resetHour = 5))
    }

    @Test
    fun resetHourStartsNewDay() {
        assertEquals(dec31.plusDays(1), DayClock.logicalDate(LocalDateTime.of(2027, 1, 1, 5, 0), resetHour = 5))
        assertEquals(dec31, DayClock.logicalDate(LocalDateTime.of(2026, 12, 31, 23, 59), resetHour = 5))
    }

    @Test
    fun midnightResetBehavesLikeCalendarDays() {
        assertEquals(dec31, DayClock.logicalDate(LocalDateTime.of(2026, 12, 31, 0, 0), resetHour = 0))
    }

    @Test
    fun nextResetIsEndOfLogicalDay() {
        assertEquals(
            LocalDateTime.of(2027, 1, 1, 5, 0),
            DayClock.nextReset(LocalDateTime.of(2027, 1, 1, 2, 0), resetHour = 5),
        )
        assertEquals(
            LocalDateTime.of(2027, 1, 2, 5, 0),
            DayClock.nextReset(LocalDateTime.of(2027, 1, 1, 5, 0), resetHour = 5),
        )
    }
}
