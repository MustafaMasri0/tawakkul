package com.tawakkul.feature.adhkar

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.DuaCollection
import com.tawakkul.core.model.DuaOwner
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

internal val DuaCollection.title: Int
    get() = when (this) {
        DuaCollection.Quran -> R.string.adhkar_duas_quran
        DuaCollection.Prophets -> R.string.adhkar_duas_prophets
        DuaCollection.Sunnah -> R.string.adhkar_duas_sunnah
    }

internal val DuaCollection.icon: Int
    get() = when (this) {
        DuaCollection.Quran -> R.drawable.adhkar_ic_auto_stories
        DuaCollection.Prophets -> R.drawable.adhkar_ic_history_edu
        DuaCollection.Sunnah -> R.drawable.adhkar_ic_mosque
    }

internal val DuaOwner.title: Int
    get() = when (this) {
        DuaOwner.Adam -> R.string.adhkar_dua_adam
        DuaOwner.Nuh -> R.string.adhkar_dua_nuh
        DuaOwner.Ibrahim -> R.string.adhkar_dua_ibrahim
        DuaOwner.IbrahimAndIsmail -> R.string.adhkar_dua_ibrahim_ismail
        DuaOwner.Lut -> R.string.adhkar_dua_lut
        DuaOwner.Yusuf -> R.string.adhkar_dua_yusuf
        DuaOwner.Ayyub -> R.string.adhkar_dua_ayyub
        DuaOwner.Shuayb -> R.string.adhkar_dua_shuayb
        DuaOwner.Musa -> R.string.adhkar_dua_musa
        DuaOwner.Sulayman -> R.string.adhkar_dua_sulayman
        DuaOwner.Yunus -> R.string.adhkar_dua_yunus
        DuaOwner.Zakariyya -> R.string.adhkar_dua_zakariyya
        DuaOwner.Isa -> R.string.adhkar_dua_isa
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
