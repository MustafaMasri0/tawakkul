package com.tawakkul.core.designsystem.component

import android.icu.text.DisplayContext
import android.icu.text.LocaleDisplayNames
import android.icu.util.ULocale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.R
import com.tawakkul.core.prayertimes.AsrRule
import com.tawakkul.core.prayertimes.CalculationMethod

@Composable
fun methodName(method: CalculationMethod): String = stringResource(MethodNames.getValue(method))

@Composable
fun asrName(rule: AsrRule): String = stringResource(
    when (rule) {
        AsrRule.Standard -> R.string.designsystem_asr_standard
        AsrRule.Hanafi -> R.string.designsystem_asr_hanafi
    },
)

@Composable
fun countryName(country: String): String {
    val locale = LocalConfiguration.current.locales[0]
    val names = remember(locale) {
        LocaleDisplayNames.getInstance(ULocale.forLocale(locale), DisplayContext.LENGTH_SHORT)
    }
    return names.regionDisplayName(country)
}

private val MethodNames = mapOf(
    CalculationMethod.MuslimWorldLeague to R.string.designsystem_method_muslim_world_league,
    CalculationMethod.NorthAmerica to R.string.designsystem_method_north_america,
    CalculationMethod.Egyptian to R.string.designsystem_method_egyptian,
    CalculationMethod.UmmAlQura to R.string.designsystem_method_umm_al_qura,
    CalculationMethod.Karachi to R.string.designsystem_method_karachi,
    CalculationMethod.Gulf to R.string.designsystem_method_gulf,
    CalculationMethod.Kuwait to R.string.designsystem_method_kuwait,
    CalculationMethod.Qatar to R.string.designsystem_method_qatar,
    CalculationMethod.Singapore to R.string.designsystem_method_singapore,
    CalculationMethod.Turkey to R.string.designsystem_method_turkey,
    CalculationMethod.MoonsightingCommittee to R.string.designsystem_method_moonsighting,
    CalculationMethod.Tehran to R.string.designsystem_method_tehran,
    CalculationMethod.Jafari to R.string.designsystem_method_jafari,
    CalculationMethod.France to R.string.designsystem_method_france,
    CalculationMethod.Russia to R.string.designsystem_method_russia,
)
