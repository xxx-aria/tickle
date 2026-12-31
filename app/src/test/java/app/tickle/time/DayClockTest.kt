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

    private fun at(hour: Int, minute: Int, day: Int = 31) = LocalDateTime.of(2026, 12, day, hour, minute)

    @Test
    fun highlightWindowIsThirtyMinutesEachSide() {
        val eight = 8 * 60
        assertEquals(Highlight.None, DayClock.highlight(eight, done = false, now = at(7, 29)))
        assertEquals(Highlight.Now, DayClock.highlight(eight, done = false, now = at(7, 30)))
        assertEquals(Highlight.Now, DayClock.highlight(eight, done = false, now = at(8, 0)))
        assertEquals(Highlight.Now, DayClock.highlight(eight, done = false, now = at(8, 30)))
        assertEquals(Highlight.Missed, DayClock.highlight(eight, done = false, now = at(8, 31)))
        assertEquals(Highlight.Missed, DayClock.highlight(eight, done = false, now = at(23, 0)))
    }

    @Test
    fun checkedAndUntimedItemsAreNeverHighlighted() {
        assertEquals(Highlight.None, DayClock.highlight(8 * 60, done = true, now = at(8, 0)))
        assertEquals(Highlight.None, DayClock.highlight(8 * 60, done = true, now = at(12, 0)))
        assertEquals(Highlight.None, DayClock.highlight(null, done = false, now = at(12, 0)))
    }

    @Test
    fun afterMidnightItemsComeLateInTheDay() {
        val halfPastMidnight = 30
        assertEquals(Highlight.None, DayClock.highlight(halfPastMidnight, done = false, now = at(9, 0)))
        assertEquals(Highlight.None, DayClock.highlight(halfPastMidnight, done = false, now = at(23, 59)))
        assertEquals(Highlight.Now, DayClock.highlight(halfPastMidnight, done = false, now = at(0, 0, day = 1).plusYears(1)))
        assertEquals(Highlight.Missed, DayClock.highlight(halfPastMidnight, done = false, now = at(1, 1, day = 1).plusYears(1)))
    }

    @Test
    fun windowCrossingMidnightWorks() {
        val tenToMidnight = 23 * 60 + 50
        assertEquals(Highlight.Now, DayClock.highlight(tenToMidnight, done = false, now = at(23, 30)))
        assertEquals(Highlight.Now, DayClock.highlight(tenToMidnight, done = false, now = at(0, 15, day = 1).plusYears(1)))
        assertEquals(Highlight.Missed, DayClock.highlight(tenToMidnight, done = false, now = at(0, 21, day = 1).plusYears(1)))
    }

    @Test
    fun nextChangeIsTheNearestWindowEdge() {
        val times = listOf(8 * 60, 12 * 60 + 30)
        assertEquals(at(7, 30), DayClock.nextChange(times, now = at(6, 0)))
        assertEquals(at(8, 31), DayClock.nextChange(times, now = at(7, 45)))
        assertEquals(at(12, 0), DayClock.nextChange(times, now = at(8, 31)))
        assertEquals(at(13, 1), DayClock.nextChange(times, now = at(12, 0)))
    }

    @Test
    fun nextChangeFallsBackToTheReset() {
        assertEquals(LocalDateTime.of(2027, 1, 1, 5, 0), DayClock.nextChange(emptyList(), now = at(9, 0)))
        assertEquals(LocalDateTime.of(2027, 1, 1, 5, 0), DayClock.nextChange(listOf(8 * 60), now = at(23, 0)))
    }
}
