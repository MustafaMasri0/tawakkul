package com.tawakkul.core.testing

import com.tawakkul.core.alarms.AdhanRequest
import com.tawakkul.core.alarms.AdhkarNotice
import com.tawakkul.core.alarms.AlarmSink
import com.tawakkul.core.alarms.Announcer
import com.tawakkul.core.alarms.PrayerAlarm
import com.tawakkul.core.alarms.Ringer
import com.tawakkul.core.alarms.RingerState
import com.tawakkul.core.alarms.ticks.Tick
import com.tawakkul.core.alarms.ticks.TickAlarm
import com.tawakkul.core.prayertimes.City
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAlarmSink(exactAllowed: Boolean = true) : AlarmSink {
    override val exactAllowed = MutableStateFlow(exactAllowed)

    var alarms = emptyList<PrayerAlarm>()
        private set

    override fun replaceAll(next: List<PrayerAlarm>, stillDue: List<PrayerAlarm>) {
        alarms = alarms.filter { it in stillDue } + next
    }

    fun deliver(alarm: PrayerAlarm) {
        alarms = alarms - alarm
    }
}

class FakeRinger(override var state: RingerState = RingerState.Normal) : Ringer {
    override val isQuiet: Boolean get() = state == RingerState.Quiet
}

class FakeAnnouncer(var canPlay: Boolean = true) : Announcer {
    val played = mutableListOf<AdhanRequest>()
    val notified = mutableListOf<Pair<PrayerAlarm, Boolean>>()
    val reminded = mutableListOf<Pair<AdhkarNotice, Boolean>>()
    var question: City? = null
        private set

    override fun play(adhan: AdhanRequest): Boolean {
        if (canPlay) played += adhan
        return canPlay
    }

    override fun notify(alarm: PrayerAlarm, withSound: Boolean) {
        notified += alarm to withSound
    }

    override fun remind(notice: AdhkarNotice, withSound: Boolean) {
        reminded += notice to withSound
    }

    override fun askToUpdateTimes(city: City) {
        question = city
    }

    override fun forgetUpdateQuestion() {
        question = null
    }
}

class FakeTickAlarm : TickAlarm {
    var tick: Tick? = null
        private set

    override fun set(tick: Tick?) {
        this.tick = tick
    }
}
