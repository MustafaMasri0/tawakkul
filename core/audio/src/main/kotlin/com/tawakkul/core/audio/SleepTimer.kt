package com.tawakkul.core.audio

import android.os.SystemClock
import com.tawakkul.core.audio.di.AudioScope
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SleepChoice(val minutes: Int?) {
    FifteenMinutes(minutes = 15),
    ThirtyMinutes(minutes = 30),
    FortyFiveMinutes(minutes = 45),
    OneHour(minutes = 60),
    EndOfRange(minutes = null),
}

data class Sleep(val choice: SleepChoice, val minutesLeft: Int? = choice.minutes) {
    internal val isDue: Boolean get() = minutesLeft == 0
}

@Singleton
class SleepTimer @Inject constructor(@AudioScope private val scope: CoroutineScope) {
    private val mutableSleep = MutableStateFlow<Sleep?>(null)
    private var countdown: Job? = null
    private var deadline = Long.MAX_VALUE

    val sleep: StateFlow<Sleep?> = mutableSleep.asStateFlow()

    fun choose(choice: SleepChoice?) {
        countdown?.cancel()
        mutableSleep.value = choice?.let(::Sleep)
        deadline = Long.MAX_VALUE
        val minutes = choice?.minutes ?: return
        deadline = SystemClock.elapsedRealtime() + minutes.minutes.inWholeMilliseconds
        countdown = scope.launch { countDown(choice) }
    }

    internal fun clear() = choose(null)

    internal fun clearIfOverdue() {
        if (SystemClock.elapsedRealtime() >= deadline) clear()
    }

    private suspend fun countDown(choice: SleepChoice) {
        while (true) {
            val left = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            val minutesLeft = Math.ceilDiv(left, MINUTE_MILLIS).toInt()
            mutableSleep.value = Sleep(choice, minutesLeft)
            if (minutesLeft == 0) return
            delay(left - (minutesLeft - 1) * MINUTE_MILLIS)
        }
    }

    private companion object {
        val MINUTE_MILLIS = 1.minutes.inWholeMilliseconds
    }
}
