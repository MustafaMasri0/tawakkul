package com.tawakkul.feature.prayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.countryName
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.PrayerSettings
import java.time.LocalTime
import kotlin.math.roundToInt

@Composable
internal fun IqamaScreen(state: IqamaUiState, actions: IqamaActions, modifier: Modifier = Modifier) {
    SettingsPage(stringResource(R.string.prayer_iqama_title), actions.onBack, modifier) {
        when (state) {
            IqamaUiState.Loading -> Unit

            IqamaUiState.NoCity -> item { ChooseCityItem(actions.onOpenCity) }

            is IqamaUiState.Ready -> {
                item { SectionHeader(R.string.prayer_use_mosque) }
                item { SectionNote(stringResource(R.string.prayer_mosque_note)) }
                items(Prayer.entries) { prayer ->
                    PrayerIqamaItem(
                        prayer = prayer,
                        iqama = state.prayers.getValue(prayer),
                        country = state.country,
                        onUseMosque = { actions.onUseMosque(prayer, it) },
                        onMinutesChange = { actions.onMinutesChange(prayer, it) },
                    )
                }
                item { SectionHeader(R.string.prayer_jumuah_title) }
                item { KhutbahItem(state, actions.onKhutbahChange) }
            }
        }
    }
}

@Composable
private fun PrayerIqamaItem(
    prayer: Prayer,
    iqama: PrayerIqama,
    country: String,
    onUseMosque: (Boolean) -> Unit,
    onMinutesChange: (Int) -> Unit,
) {
    val name = prayerName(prayer)
    val minutes = iqama.mosque ?: iqama.published
    val detail = if (minutes == null) {
        noPublishedTime(country)
    } else {
        stringResource(
            R.string.prayer_iqama_detail,
            clockTime(iqama.adhan.plusMinutes(minutes.toLong())),
            stringResource(R.string.prayer_after_adhan, localizedNumber(minutes)),
            if (iqama.mosque == null) countryDefault(country) else stringResource(R.string.prayer_my_mosque),
        )
    }
    val index = prayer.ordinal
    val usesMosque = iqama.mosque != null
    val count = if (usesMosque) Prayer.entries.size + 1 else Prayer.entries.size
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        SwitchItem(name, detail, index, count, checked = usesMosque, onChange = onUseMosque)
        if (iqama.mosque != null) MinutesItem(name, iqama.mosque, index, onMinutesChange)
    }
}

@Composable
private fun SwitchItem(
    title: String,
    detail: String,
    index: Int,
    count: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)
    val colors = itemColors()
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onChange,
        shapes = shapes.copy(selectedShape = shapes.shape),
        colors = colors.copy(
            selectedContainerColor = colors.containerColor,
            selectedContentColor = colors.contentColor,
            selectedSupportingContentColor = colors.supportingContentColor,
        ),
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        supportingContent = { Text(detail) },
    ) {
        Text(title)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MinutesItem(prayer: String, minutes: Int, index: Int, onChange: (Int) -> Unit) {
    val label = stringResource(R.string.prayer_minutes_after, prayer)
    var requested by remember { mutableIntStateOf(minutes) }
    val spoken = stringResource(R.string.prayer_after_adhan, localizedNumber(requested))
    val range = PrayerSettings.IqamaMinutes
    val slider = rememberSliderState(
        value = minutes.toFloat(),
        trackRange = range.first.toFloat()..range.last.toFloat(),
    )
    val request = { next: Int ->
        requested = next
        slider.value = next.toFloat()
        onChange(next)
    }
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = index, count = Prayer.entries.size),
        colors = itemColors(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.prayer_gap)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(
                StepperButton(stringResource(R.string.prayer_minute_less, prayer), requested > range.first) {
                    request(requested - 1)
                },
                R.drawable.prayer_ic_remove,
            )
            Slider(
                state = slider,
                onValueChange = {
                    slider.value = it
                    val next = it.roundToInt()
                    if (next != requested) {
                        requested = next
                        onChange(next)
                    }
                },
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = label
                    stateDescription = spoken
                },
            )
            StepButton(
                StepperButton(stringResource(R.string.prayer_minute_more, prayer), requested < range.last) {
                    request(requested + 1)
                },
                R.drawable.prayer_ic_add,
            )
        }
    }
}

@Composable
private fun KhutbahItem(state: IqamaUiState.Ready, onChange: (LocalTime?) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val time = state.mosqueKhutbah ?: state.publishedKhutbah
    val detail = if (time == null) {
        noPublishedTime(state.country)
    } else {
        stringResource(
            R.string.prayer_khutbah_detail,
            clockTime(time),
            if (state.mosqueKhutbah == null) {
                countryDefault(state.country)
            } else {
                stringResource(R.string.prayer_my_mosque)
            },
        )
    }
    val count = if (state.mosqueKhutbah == null) 1 else 2
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        SwitchItem(
            title = stringResource(R.string.prayer_khutbah),
            detail = detail,
            index = 0,
            count = count,
            checked = state.mosqueKhutbah != null,
            onChange = { if (it) choosing = true else onChange(null) },
        )
        if (state.mosqueKhutbah != null) {
            LinkItem(
                title = stringResource(R.string.prayer_change_khutbah),
                detail = null,
                index = 1,
                count = count,
                onClick = { choosing = true },
            )
        }
    }
    if (choosing) {
        KhutbahDialog(
            initial = time ?: UsualKhutbah,
            onDismiss = { choosing = false },
            onConfirm = {
                choosing = false
                onChange(it)
            },
        )
    }
}

@Composable
private fun countryDefault(country: String): String = if (country.isEmpty()) {
    stringResource(R.string.prayer_published_time)
} else {
    stringResource(R.string.prayer_country_default, countryName(country))
}

@Composable
private fun noPublishedTime(country: String): String = if (country.isEmpty()) {
    stringResource(R.string.prayer_no_published_time)
} else {
    stringResource(R.string.prayer_no_published_time_in, countryName(country))
}

private val UsualKhutbah = LocalTime.of(12, 30)
