package com.tawakkul.feature.adhkar

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.SetProgress

internal val AdhkarSet.title: Int
    get() = when (this) {
        AdhkarSet.Morning -> R.string.adhkar_morning_title
        AdhkarSet.Evening -> R.string.adhkar_evening_title
        AdhkarSet.AfterPrayer -> R.string.adhkar_after_prayer_title
        AdhkarSet.Sleep -> R.string.adhkar_sleep_title
    }

internal val AdhkarSet.shortTitle: Int
    get() = when (this) {
        AdhkarSet.Morning -> R.string.adhkar_morning
        AdhkarSet.Evening -> R.string.adhkar_evening
        AdhkarSet.AfterPrayer -> R.string.adhkar_after_prayer
        AdhkarSet.Sleep -> R.string.adhkar_sleep
    }

internal val AdhkarSet.time: Int
    get() = when (this) {
        AdhkarSet.Morning -> R.string.adhkar_morning_time
        AdhkarSet.Evening -> R.string.adhkar_evening_time
        AdhkarSet.AfterPrayer -> R.string.adhkar_after_prayer_time
        AdhkarSet.Sleep -> R.string.adhkar_sleep_time
    }

internal val AdhkarSet.icon: Int
    get() = when (this) {
        AdhkarSet.Morning -> R.drawable.adhkar_ic_wb_sunny
        AdhkarSet.Evening -> R.drawable.adhkar_ic_wb_twilight
        AdhkarSet.AfterPrayer -> R.drawable.adhkar_ic_mosque
        AdhkarSet.Sleep -> R.drawable.adhkar_ic_bedtime
    }

@Composable
internal fun momentLabel(progress: SetProgress): String {
    val prayer = when (progress.set) {
        AdhkarSet.Morning -> Prayer.Fajr
        AdhkarSet.Evening -> Prayer.Asr
        AdhkarSet.AfterPrayer -> progress.prayer
        AdhkarSet.Sleep -> Prayer.Isha
    } ?: return stringResource(progress.set.time)
    return stringResource(R.string.adhkar_after, prayerName(prayer))
}
