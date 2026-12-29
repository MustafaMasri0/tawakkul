package com.tawakkul.core.alarms.notify

import android.content.Context
import android.icu.text.ListFormatter
import com.tawakkul.core.alarms.AdhkarNotice
import com.tawakkul.core.alarms.AlarmKind
import com.tawakkul.core.alarms.R
import com.tawakkul.core.designsystem.component.adhkarSetNameResource
import com.tawakkul.core.designsystem.component.formatClock
import com.tawakkul.core.designsystem.component.prayerNameResource
import com.tawakkul.core.model.AdhkarSet
import java.time.Instant
import java.time.ZoneId

internal fun Context.time(at: Instant): String = formatClock(at.atZone(ZoneId.systemDefault()).toLocalTime(), this)

internal fun Context.reminderText(notice: AdhkarNotice): Pair<String, String> {
    val (alarm, sets) = notice
    val main = getString(adhkarSetNameResource(sets.last()))
    return when {
        alarm.kind == AlarmKind.EveningUnfinished ->
            getString(R.string.alarms_evening_unfinished) to
                getString(R.string.alarms_evening_unfinished_text, time(alarm.prayerTime))

        sets.size > 1 -> main to together(sets)

        sets.last() == AdhkarSet.Sleep -> main to getString(R.string.alarms_before_sleep)

        else -> main to getString(
            R.string.alarms_after_prayer,
            getString(prayerNameResource(alarm.prayer, alarm.isJumuah)),
        )
    }
}

private fun Context.together(sets: List<AdhkarSet>): String = when (sets) {
    listOf(AdhkarSet.AfterPrayer, AdhkarSet.Morning) ->
        getString(R.string.alarms_after_prayer_and_morning)

    listOf(AdhkarSet.AfterPrayer, AdhkarSet.Evening) ->
        getString(R.string.alarms_after_prayer_and_evening)

    listOf(AdhkarSet.AfterPrayer, AdhkarSet.Sleep) -> getString(R.string.alarms_after_prayer_and_sleep)

    else -> ListFormatter.getInstance(resources.configuration.locales[0])
        .format(sets.map { getString(adhkarSetNameResource(it)) })
}
