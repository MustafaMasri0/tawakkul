package com.tawakkul.feature.adhkar

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.adhkarSetIcon
import com.tawakkul.core.designsystem.component.adhkarSetNameResource
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.SetProgress

internal val AdhkarSet.title: Int get() = adhkarSetNameResource(this)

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

internal val AdhkarSet.icon: Int get() = adhkarSetIcon(this)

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
