package com.tawakkul.feature.prayer

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.hijriDate
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.designsystem.component.methodName
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.designsystem.component.signedNumber
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.navigation.CalculationChoice
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerSettings
import java.time.LocalTime

@Composable
internal fun CalculationScreen(state: CalculationUiState, actions: CalculationActions, modifier: Modifier = Modifier) {
    SettingsPage(stringResource(R.string.prayer_calculation_title), actions.onBack, modifier) {
        when (state) {
            CalculationUiState.Loading -> Unit

            CalculationUiState.NoCity -> item { ChooseCityItem(actions.onOpenCity) }

            is CalculationUiState.Ready -> {
                item { CityLink(state.place, actions.onOpenCity) }
                itemsIndexed(CalculationChoice.entries) { index, choice ->
                    ChoiceLink(choice, state, index + 1) { actions.onOpenChoice(choice) }
                }
                item { SectionHeader(R.string.prayer_adjust_title) }
                item { SectionNote(stringResource(R.string.prayer_adjust_note)) }
                itemsIndexed(Prayer.entries) { index, prayer ->
                    AdjustItem(
                        prayer = prayer,
                        adhan = state.adhan.getValue(prayer),
                        minutes = state.settings.minutes[prayer] ?: 0,
                        index = index,
                        onMove = { actions.onMoveAdhan(prayer, it) },
                    )
                }
                item { SectionHeader(R.string.prayer_hijri_title) }
                item { SectionNote(stringResource(R.string.prayer_hijri_detail)) }
                item { HijriItem(state, actions.onMoveHijri) }
            }
        }
    }
}

@Composable
private fun CityLink(place: Place, onClick: () -> Unit) {
    val detail = if (place.chosenByHand) R.string.prayer_city_chosen else R.string.prayer_use_location_detail
    LinkItem(place.city.name(isArabicUi()), stringResource(detail), index = 0, CALCULATION_ROWS, onClick)
}

@Composable
private fun ChoiceLink(choice: CalculationChoice, state: CalculationUiState.Ready, index: Int, onClick: () -> Unit) {
    val hasOwnRule = state.calculation.hasOwnFarNorthRule
    val detail = when (choice) {
        CalculationChoice.Method -> methodName(state.calculation.method)
        CalculationChoice.Asr -> asrRuleName(state.calculation.asr)
        CalculationChoice.FarNorth if hasOwnRule -> stringResource(R.string.prayer_far_north_own)
        CalculationChoice.FarNorth -> farNorthName(state.settings.farNorth)
    }
    LinkItem(
        title = stringResource(choice.title),
        detail = if (choice.isAutomatic(state.settings)) automatic(detail) else detail,
        index = index,
        count = CALCULATION_ROWS,
        onClick = onClick,
        enabled = choice != CalculationChoice.FarNorth || !hasOwnRule,
    )
}

@Composable
private fun AdjustItem(prayer: Prayer, adhan: LocalTime, minutes: Int, index: Int, onMove: (Int) -> Unit) {
    val name = prayerName(prayer)
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = index, count = Prayer.entries.size),
        colors = itemColors(),
        supportingContent = { Text(clockTime(adhan)) },
        trailingContent = {
            Stepper(
                value = stringResource(R.string.prayer_minutes, signedNumber(minutes)),
                lower = StepperButton(
                    label = stringResource(R.string.prayer_minute_earlier, name),
                    enabled = minutes > PrayerSettings.AdhanMinutes.first,
                    onClick = { onMove(-1) },
                ),
                higher = StepperButton(
                    label = stringResource(R.string.prayer_minute_later, name),
                    enabled = minutes < PrayerSettings.AdhanMinutes.last,
                    onClick = { onMove(1) },
                ),
            )
        },
    ) {
        Text(name)
    }
}

@Composable
private fun HijriItem(state: CalculationUiState.Ready, onMove: (Int) -> Unit) {
    val days = state.settings.hijriDays
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = itemColors(),
        trailingContent = {
            Stepper(
                value = signedNumber(days),
                lower = StepperButton(
                    label = stringResource(R.string.prayer_day_earlier),
                    enabled = days > PrayerSettings.HijriDays.first,
                    onClick = { onMove(-1) },
                ),
                higher = StepperButton(
                    label = stringResource(R.string.prayer_day_later),
                    enabled = days < PrayerSettings.HijriDays.last,
                    onClick = { onMove(1) },
                ),
            )
        },
    ) {
        Text(hijriDate(state.hijriDate))
    }
}

private fun CalculationChoice.isAutomatic(settings: PrayerSettings): Boolean = when (this) {
    CalculationChoice.Method -> settings.method == null
    CalculationChoice.Asr -> settings.asr == null
    CalculationChoice.FarNorth -> false
}

private val CALCULATION_ROWS = 1 + CalculationChoice.entries.size
