package com.tawakkul.feature.prayer

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.designsystem.component.countryName
import com.tawakkul.core.designsystem.component.localizedDecimal
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.methodName
import com.tawakkul.core.navigation.CalculationChoice
import com.tawakkul.core.prayertimes.AsrRule
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.CalculationMethod
import com.tawakkul.core.prayertimes.FarNorthRule
import com.tawakkul.core.prayertimes.twilight

@Composable
internal fun CalculationChoiceScreen(
    choice: CalculationChoice,
    state: CalculationUiState,
    actions: ChoiceActions,
    modifier: Modifier = Modifier,
) {
    SettingsPage(stringResource(choice.title), actions.onBack, modifier) {
        if (state !is CalculationUiState.Ready) return@SettingsPage
        val country = state.place.city.country
        val settings = state.settings
        when (choice) {
            CalculationChoice.Method -> options(
                choices = listOf(null) + CalculationMethod.entries,
                selected = settings.method,
                onSelect = actions.onChooseMethod,
                name = { if (it == null) automatic(methodName(state.usual.method)) else methodName(it) },
                detail = { if (it == null) usualIn(country) else methodDetail(it) },
            )

            CalculationChoice.Asr -> options(
                choices = listOf(null) + AsrRule.entries,
                selected = settings.asr,
                onSelect = actions.onChooseAsr,
                name = { if (it == null) automatic(asrRuleName(state.usual.asr)) else asrRuleName(it) },
                detail = { if (it == null) usualIn(country) else stringResource(it.detail) },
            )

            CalculationChoice.FarNorth -> options(
                choices = listOf(null) + FarNorthRule.entries,
                selected = settings.farNorth,
                onSelect = actions.onChooseFarNorth,
                name = { farNorthName(it) },
                detail = { stringResource(it.detail) },
            )
        }
    }
}

private fun <T> LazyListScope.options(
    choices: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    name: @Composable (T) -> String,
    detail: @Composable (T) -> String,
) = itemsIndexed(choices) { index, choice ->
    SegmentedListItem(
        selected = choice == selected,
        onClick = { onSelect(choice) },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = choices.size),
        colors = itemColors(),
        leadingContent = { RadioButton(selected = choice == selected, onClick = null) },
        supportingContent = { Text(detail(choice)) },
        modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton },
    ) {
        Text(name(choice))
    }
}

internal val CalculationChoice.title: Int
    get() = when (this) {
        CalculationChoice.Method -> R.string.prayer_method
        CalculationChoice.Asr -> R.string.prayer_asr
        CalculationChoice.FarNorth -> R.string.prayer_far_north
    }

internal val Calculation.hasOwnFarNorthRule: Boolean get() = method == CalculationMethod.MoonsightingCommittee

@Composable
internal fun automatic(name: String): String = stringResource(R.string.prayer_automatic_choice, name)

@Composable
internal fun asrRuleName(rule: AsrRule): String = stringResource(
    when (rule) {
        AsrRule.Standard -> R.string.prayer_asr_standard
        AsrRule.Hanafi -> R.string.prayer_asr_hanafi
    },
)

@Composable
internal fun farNorthName(rule: FarNorthRule?): String = stringResource(
    when (rule) {
        null -> R.string.prayer_automatic
        FarNorthRule.MiddleOfTheNight -> R.string.prayer_far_north_middle
        FarNorthRule.SeventhOfTheNight -> R.string.prayer_far_north_seventh
        FarNorthRule.TwilightAngle -> R.string.prayer_far_north_angle
    },
)

@Composable
private fun usualIn(country: String): String = if (country.isEmpty()) {
    stringResource(R.string.prayer_usual_here)
} else {
    stringResource(R.string.prayer_usual_in, countryName(country))
}

@Composable
private fun methodDetail(method: CalculationMethod): String {
    val twilight = method.twilight
    val fajr = localizedDecimal(twilight.fajr.toFloat())
    return if (twilight.ishaMinutes > 0) {
        stringResource(R.string.prayer_method_minutes, fajr, localizedNumber(twilight.ishaMinutes))
    } else {
        stringResource(R.string.prayer_method_angles, fajr, localizedDecimal(twilight.isha.toFloat()))
    }
}

private val AsrRule.detail: Int
    get() = when (this) {
        AsrRule.Standard -> R.string.prayer_asr_standard_detail
        AsrRule.Hanafi -> R.string.prayer_asr_hanafi_detail
    }

private val FarNorthRule?.detail: Int
    get() = when (this) {
        null -> R.string.prayer_far_north_automatic_detail
        FarNorthRule.MiddleOfTheNight -> R.string.prayer_far_north_middle_detail
        FarNorthRule.SeventhOfTheNight -> R.string.prayer_far_north_seventh_detail
        FarNorthRule.TwilightAngle -> R.string.prayer_far_north_angle_detail
    }
