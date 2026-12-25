package com.tawakkul.feature.hub

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.FittedText
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.Prayer
import java.time.Instant

@Composable
internal fun PrayerList(
    times: PrayerTimes.Ready,
    alertsOn: Set<Prayer>,
    onOpenAlerts: (Prayer) -> Unit,
    links: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showsIqama = times.iqama != null
    Surface(
        shape = MaterialTheme.shapes.largeIncreased.copy(
            topStart = MaterialTheme.shapes.extraSmall.topStart,
            topEnd = MaterialTheme.shapes.extraSmall.topEnd,
        ),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(dimensionResource(R.dimen.hub_list_padding))) {
            Header(showsIqama)
            Prayer.entries.forEach { prayer ->
                PrayerRow(times, prayer, RowAlerts(prayer in alertsOn) { onOpenAlerts(prayer) })
                if (prayer == Prayer.Fajr) {
                    TimeRow(
                        name = stringResource(R.string.hub_sunrise),
                        adhan = times.clock(times.today.sunrise),
                        iqama = if (showsIqama) stringResource(R.string.hub_no_iqama) else null,
                    )
                }
            }
            MoreTimes(times)
            links()
        }
    }
}

@Composable
private fun PrayerRow(times: PrayerTimes.Ready, prayer: Prayer, alerts: RowAlerts) {
    val isJumuah = prayer == Prayer.Dhuhr && times.isFriday
    val name = prayerName(prayer, isJumuah)
    val adhan = times.clock(times.today.adhan.getValue(prayer))
    val khutbah = times.khutbah?.takeIf { isJumuah }?.let { clockTime(it) }
    val spokenKhutbah = khutbah?.let { stringResource(R.string.hub_khutbah, it) }
    val iqama = times.iqama?.get(prayer)?.let { times.clock(it) }
    val spokenIqama = iqama?.let { stringResource(R.string.hub_iqama_at, it) }
    val next = if (prayer == times.next.prayer) nextLabel(times) else null
    TimeRow(
        name = name,
        adhan = adhan,
        iqama = if (times.iqama == null) null else khutbah ?: iqama ?: stringResource(R.string.hub_no_iqama),
        note = joined(R.string.hub_notes, next, spokenKhutbah.takeIf { times.iqama == null }),
        isNext = next != null,
        spoken = joined(
            R.string.hub_spoken_time,
            name,
            next,
            stringResource(R.string.hub_adhan_at, adhan),
            spokenIqama,
            spokenKhutbah,
        ).orEmpty(),
        alerts = alerts,
    )
}

@Composable
private fun nextLabel(times: PrayerTimes.Ready): String {
    val isTomorrow = times.next.date > times.now.toLocalDate()
    return stringResource(if (isTomorrow) R.string.hub_next_tomorrow else R.string.hub_next)
}

@Composable
private fun joined(@StringRes separator: Int, vararg parts: String?): String? =
    parts.filterNotNull().reduceOrNull { first, second -> stringResource(separator, first, second) }

@Composable
private fun MoreTimes(times: PrayerTimes.Ready) {
    var open by rememberSaveable { mutableStateOf(false) }
    val state = stringResource(if (open) R.string.hub_expanded else R.string.hub_collapsed)
    val noColumn = if (times.iqama == null) null else ""
    AnimatedVisibility(open) {
        Column {
            listOf(
                R.string.hub_imsak to times.today.imsak,
                R.string.hub_duha to times.today.duha,
                R.string.hub_midnight to times.today.midnight,
                R.string.hub_last_third to times.today.lastThird,
            ).forEach { (name, time) -> TimeRow(stringResource(name), times.clock(time), noColumn) }
        }
    }
    TextButton(
        onClick = { open = !open },
        modifier = Modifier.fillMaxWidth().semantics { stateDescription = state },
    ) {
        Text(stringResource(R.string.hub_more_times))
        Icon(
            painter = painterResource(DesignR.drawable.designsystem_ic_expand_more),
            contentDescription = null,
            modifier = Modifier.rotate(if (open) HALF_TURN else 0f),
        )
    }
}

@Composable
private fun Header(showsIqama: Boolean) {
    val style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = dimensionResource(R.dimen.hub_header_height))
            .padding(horizontal = dimensionResource(R.dimen.hub_row_padding))
            .clearAndSetSemantics {},
    ) {
        Text(stringResource(R.string.hub_prayer), style = style, modifier = Modifier.weight(NAME_WEIGHT))
        EndText(stringResource(R.string.hub_adhan), style, Modifier.weight(1f))
        if (showsIqama) EndText(stringResource(R.string.hub_iqama), style, Modifier.weight(1f))
        BellSpace()
    }
}

@Composable
private fun TimeRow(
    name: String,
    adhan: String,
    iqama: String?,
    note: String? = null,
    isNext: Boolean = false,
    spoken: String = stringResource(R.string.hub_spoken_time, name, adhan),
    alerts: RowAlerts? = null,
) {
    val colors = MaterialTheme.colorScheme
    val time = MaterialTheme.typography.bodyLarge
    val emphasis = if (isNext) time.copy(fontWeight = FontWeight.Medium) else time
    Surface(
        color = if (isNext) colors.primaryContainer else Color.Transparent,
        contentColor = if (isNext) colors.onPrimaryContainer else colors.onSurface,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.rowSemantics(spoken, alerts),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .then(if (alerts == null) Modifier else Modifier.clickable(onClick = alerts.onOpen))
                .heightIn(min = dimensionResource(R.dimen.hub_row_height))
                .padding(horizontal = dimensionResource(R.dimen.hub_row_padding)),
        ) {
            Column(Modifier.weight(NAME_WEIGHT)) {
                Text(
                    text = name,
                    autoSize = TextAutoSize.StepBased(maxFontSize = emphasis.fontSize),
                    maxLines = 1,
                    style = emphasis,
                )
                if (note != null) Text(note, style = MaterialTheme.typography.labelMedium)
            }
            EndText(adhan, emphasis, Modifier.weight(1f))
            if (iqama != null) {
                val quiet = if (isNext) LocalContentColor.current else colors.onSurfaceVariant
                EndText(iqama, time.copy(color = quiet), Modifier.weight(1f))
            }
            if (alerts == null) BellSpace() else Bell(alerts.isOn, isNext)
        }
    }
}

@Composable
private fun EndText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    val gap = dimensionResource(R.dimen.hub_column_gap)
    FittedText(text, style, modifier.padding(start = gap), style.color, TextAlign.End)
}

@Composable
private fun PrayerTimes.Ready.clock(time: Instant): String = clockTime(time.atZone(zone).toLocalTime())

private const val NAME_WEIGHT = 1.2f
private const val HALF_TURN = 180f
