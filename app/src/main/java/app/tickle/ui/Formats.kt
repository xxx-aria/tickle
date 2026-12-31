package app.tickle.ui

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Ukrainian = Locale.forLanguageTag("uk")
private val FullDate = DateTimeFormatter.ofPattern("EEEE, d MMMM", Ukrainian)
private val MonthYear = DateTimeFormatter.ofPattern("LLLL yyyy", Ukrainian)

/** "четвер, 31 грудня" */
fun formatFullDate(date: LocalDate): String = date.format(FullDate)

/** "грудень 2026" */
fun formatMonth(month: YearMonth): String = month.format(MonthYear)

/** Minutes after midnight as 24-hour "08:05". */
fun formatTime(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)
