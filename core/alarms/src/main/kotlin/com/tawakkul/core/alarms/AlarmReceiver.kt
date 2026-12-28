package com.tawakkul.core.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tawakkul.core.alarms.countdown.CountdownWatcher
import com.tawakkul.core.alarms.di.AlarmScope
import com.tawakkul.core.alarms.silence.PrayerSilence
import com.tawakkul.core.alarms.ticks.MinuteTicks
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {
    @Inject
    lateinit var alarms: PrayerAlarms

    @Inject
    lateinit var ticks: MinuteTicks

    @Inject
    @AlarmScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val alarm = intent.alarm() ?: return
        finishLater(scope) {
            alarms.onAlarm(alarm)
            ticks.tick()
        }
    }

    companion object {
        internal fun intent(context: Context, slot: Slot): Intent =
            Intent(context, AlarmReceiver::class.java).setAction(slot.name)
    }
}

@AndroidEntryPoint
class PhoneChangesReceiver : BroadcastReceiver() {
    @Inject
    lateinit var alarms: PrayerAlarms

    @Inject
    lateinit var silence: PrayerSilence

    @Inject
    lateinit var ticks: MinuteTicks

    @Inject
    @AlarmScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        finishLater(scope) {
            silence.update()
            if (intent.action == Intent.ACTION_TIMEZONE_CHANGED) alarms.onTimeZoneChanged() else alarms.schedule()
            ticks.tick()
        }
    }
}

@AndroidEntryPoint
class TickReceiver : BroadcastReceiver() {
    @Inject
    lateinit var ticks: MinuteTicks

    @Inject
    @AlarmScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) = finishLater(scope) { ticks.tick() }

    internal companion object {
        const val ACTION_TICK = "com.tawakkul.tick"
        const val ACTION_LATE_TICK = "com.tawakkul.late_tick"
        const val ACTION_IDLE_TICK = "com.tawakkul.idle_tick"

        fun intent(context: Context, action: String): Intent =
            Intent(context, TickReceiver::class.java).setAction(action)
    }
}

@AndroidEntryPoint
class SilenceReceiver : BroadcastReceiver() {
    @Inject
    lateinit var silence: PrayerSilence

    @Inject
    @AlarmScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) = finishLater(scope) { silence.update() }

    internal companion object {
        const val ACTION_CHANGE = "com.tawakkul.silence.change"
        const val ACTION_CHECK = "com.tawakkul.silence.check"

        fun intent(context: Context, action: String): Intent =
            Intent(context, SilenceReceiver::class.java).setAction(action)
    }
}

@AndroidEntryPoint
class CountdownDismissedReceiver : BroadcastReceiver() {
    @Inject
    lateinit var countdown: CountdownWatcher

    @Inject
    @AlarmScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) = finishLater(scope) { countdown.onDismissed() }

    internal companion object {
        fun intent(context: Context): Intent = Intent(context, CountdownDismissedReceiver::class.java)
    }
}

private fun BroadcastReceiver.finishLater(scope: CoroutineScope, work: suspend () -> Unit) {
    val result = goAsync()
    val job = scope.launch { work() }
    scope.launch {
        withTimeoutOrNull(LongestBroadcast) { job.join() }
        result?.finish()
    }
}

private val LongestBroadcast = 8.seconds
