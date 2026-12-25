package com.tawakkul.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.hijriDate
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.Prayer

@Composable
internal fun DayTimes(day: SelectedDay, hijriDays: Int, modifier: Modifier = Modifier) {
    Column(modifier) {
        Column(
            Modifier
                .padding(
                    horizontal = dimensionResource(R.dimen.calendar_row_padding),
                    vertical = dimensionResource(R.dimen.calendar_title_padding),
                )
                .semantics(mergeDescendants = true) {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
        ) {
            Text(dayTitle(day.date), style = MaterialTheme.typography.titleMedium)
            Text(
                text = hijriDate(day.date.plusDays(hijriDays.toLong())),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(shape = MaterialTheme.shapes.largeIncreased, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(dimensionResource(R.dimen.calendar_card_padding))) {
                Header(showsIqama = day.iqama != null)
                Prayer.entries.forEach { prayer ->
                    PrayerRow(day, prayer)
                    if (prayer == Prayer.Fajr) SunriseRow(day)
                }
            }
        }
    }
}

@Composable
private fun PrayerRow(day: SelectedDay, prayer: Prayer) {
    val isJumuah = prayer == Prayer.Dhuhr && day.isFriday
    val name = prayerName(prayer, isJumuah)
    val adhan = clockTime(day.adhan.getValue(prayer))
    val khutbah = day.khutbah?.takeIf { isJumuah }?.let { clockTime(it) }
    val iqama = day.iqama?.get(prayer)?.let { clockTime(it) }
    val spoken = stringResource(R.string.calendar_spoken_adhan, name, adhan)
    val spokenKhutbah = khutbah?.let { stringResource(R.string.calendar_khutbah, it) }
    val spokenIqama = iqama?.let { stringResource(R.string.calendar_spoken_iqama, it) }
    TimeRow(
        name = name,
        adhan = adhan,
        iqama = if (day.iqama == null) null else khutbah ?: iqama ?: stringResource(R.string.calendar_no_iqama),
        note = spokenKhutbah.takeIf { day.iqama == null },
        spoken = (spokenIqama ?: spokenKhutbah)?.let { stringResource(R.string.calendar_spoken, spoken, it) } ?: spoken,
    )
}

@Composable
private fun SunriseRow(day: SelectedDay) {
    val name = stringResource(R.string.calendar_sunrise)
    val time = clockTime(day.sunrise)
    TimeRow(
        name = name,
        adhan = time,
        iqama = if (day.iqama == null) null else stringResource(R.string.calendar_no_iqama),
        spoken = stringResource(R.string.calendar_spoken, name, time),
    )
}

@Composable
private fun Header(showsIqama: Boolean) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val style = MaterialTheme.typography.labelMedium
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.calendar_column_gap)),
        modifier = Modifier
            .padding(
                horizontal = dimensionResource(R.dimen.calendar_row_padding),
                vertical = dimensionResource(R.dimen.calendar_week_gap),
            )
            .clearAndSetSemantics {},
    ) {
        Text(stringResource(R.string.calendar_prayer), Modifier.weight(NAME_WEIGHT), color = quiet, style = style)
        EndText(stringResource(R.string.calendar_adhan), style, Modifier.weight(1f), quiet)
        if (showsIqama) EndText(stringResource(R.string.calendar_iqama), style, Modifier.weight(1f), quiet)
    }
}

@Composable
private fun TimeRow(name: String, adhan: String, iqama: String?, spoken: String, note: String? = null) {
    val style = MaterialTheme.typography.bodyLarge
    val time = style.copy(fontFeatureSettings = TABULAR_NUMBERS)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.calendar_column_gap)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = dimensionResource(R.dimen.calendar_row_height))
            .padding(horizontal = dimensionResource(R.dimen.calendar_row_padding))
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        val column = Modifier.weight(1f)
        Column(Modifier.weight(NAME_WEIGHT)) {
            Text(name, style = style)
            if (note != null) Text(note, style = MaterialTheme.typography.labelMedium)
        }
        EndText(adhan, time, column)
        if (iqama != null) EndText(iqama, time, column, MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EndText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    Text(
        text = text,
        autoSize = TextAutoSize.StepBased(maxFontSize = style.fontSize),
        maxLines = 1,
        style = style,
        color = color,
        textAlign = TextAlign.End,
        modifier = modifier,
    )
}

private const val NAME_WEIGHT = 1.4f
private const val TABULAR_NUMBERS = "tnum"
