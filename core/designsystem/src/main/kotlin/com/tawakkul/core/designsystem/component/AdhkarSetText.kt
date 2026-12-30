package com.tawakkul.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.tawakkul.core.designsystem.R
import com.tawakkul.core.model.AdhkarSet

@StringRes
fun adhkarSetNameResource(set: AdhkarSet): Int = when (set) {
    AdhkarSet.Morning -> R.string.designsystem_adhkar_morning
    AdhkarSet.Evening -> R.string.designsystem_adhkar_evening
    AdhkarSet.AfterPrayer -> R.string.designsystem_adhkar_after_prayer
    AdhkarSet.Sleep -> R.string.designsystem_adhkar_sleep
}

@StringRes
fun adhkarSetShortNameResource(set: AdhkarSet): Int = when (set) {
    AdhkarSet.Morning -> R.string.designsystem_adhkar_morning_short
    AdhkarSet.Evening -> R.string.designsystem_adhkar_evening_short
    AdhkarSet.AfterPrayer -> R.string.designsystem_adhkar_after_prayer_short
    AdhkarSet.Sleep -> R.string.designsystem_adhkar_sleep_short
}

@DrawableRes
fun adhkarSetIcon(set: AdhkarSet): Int = when (set) {
    AdhkarSet.Morning -> R.drawable.designsystem_ic_wb_sunny
    AdhkarSet.Evening -> R.drawable.designsystem_ic_wb_twilight
    AdhkarSet.AfterPrayer -> R.drawable.designsystem_ic_mosque
    AdhkarSet.Sleep -> R.drawable.designsystem_ic_bedtime
}
