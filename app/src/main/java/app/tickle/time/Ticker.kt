package app.tickle.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.LocalDateTime

/** Emits the current time now and then at the start of every minute while collected. */
fun minuteTicks(time: TimeSource): Flow<LocalDateTime> = flow {
    while (true) {
        val now = time.now()
        emit(now)
        val msIntoMinute = now.second * 1_000L + now.nano / 1_000_000L
        delay(60_000L - msIntoMinute)
    }
}
