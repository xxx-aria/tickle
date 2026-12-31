package app.tickle.ui.today

/** Formats minutes after midnight as 24-hour "HH:MM". */
fun formatTime(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)
