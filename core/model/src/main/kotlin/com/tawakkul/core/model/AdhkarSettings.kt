package com.tawakkul.core.model

import java.time.Instant
import java.time.LocalTime

data class AdhkarSettings(
    val textSize: Int = AdhkarTextSize.DEFAULT,
    val translation: Boolean = true,
    val transliteration: Boolean = false,
    val plainReading: Boolean = false,
    val vibration: Boolean = true,
    val reminders: Set<AdhkarReminder> = AdhkarReminder.AroundTheDay,
    val remindersChosen: Boolean = false,
    val sleepTime: LocalTime = SleepTime,
    val timesAskedToRemind: Int = 0,
    val timesSleepOffered: Int = 0,
    val closed: Map<AdhkarSet, Instant> = emptyMap(),
) {
    val mayAskToRemind: Boolean get() = !remindersChosen && timesAskedToRemind < TIMES_ASKED

    val mayOfferSleep: Boolean get() = AdhkarReminder.Sleep !in reminders && timesSleepOffered < TIMES_ASKED

    fun remindersOn(notificationsAllowed: Boolean): Set<AdhkarReminder> =
        if (remindersChosen || notificationsAllowed) reminders else reminders - AdhkarReminder.AroundTheDay

    fun choosing(reminder: AdhkarReminder, isOn: Boolean, notificationsAllowed: Boolean): AdhkarSettings {
        val shown = remindersOn(notificationsAllowed)
        return copy(reminders = if (isOn) shown + reminder else shown - reminder, remindersChosen = true)
    }

    fun askedToRemind(): AdhkarSettings {
        val asked = timesAskedToRemind + 1
        val unanswered = asked >= TIMES_ASKED
        return copy(
            timesAskedToRemind = asked,
            reminders = if (unanswered) reminders - AdhkarReminder.AroundTheDay else reminders,
        )
    }

    fun answeringToRemind(yes: Boolean): AdhkarSettings {
        val around = AdhkarReminder.AroundTheDay
        return copy(reminders = if (yes) reminders + around else reminders - around, remindersChosen = true)
    }

    fun answeringSleep(yes: Boolean): AdhkarSettings = copy(
        reminders = if (yes) reminders + AdhkarReminder.Sleep else reminders,
        timesSleepOffered = TIMES_ASKED,
    )

    companion object {
        private const val TIMES_ASKED = 2
        val SleepTime: LocalTime = LocalTime.of(22, 30)
    }
}

object AdhkarTextSize {
    const val DEFAULT = 24

    val sizes = TextSizes(min = 20, max = 36, step = 4)
}
