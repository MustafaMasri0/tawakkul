package com.tawakkul.feature.prayer

import android.icu.text.ListFormatter
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.alarms.AlarmKind
import com.tawakkul.core.alarms.health.HealthReport
import com.tawakkul.core.alarms.health.PhoneMaker
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.adhkarSetNameResource
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.ExpectedAlert
import java.time.ZoneId

@Composable
internal fun AlertHealthScreen(report: HealthReport?, actions: AlertHealthActions, modifier: Modifier = Modifier) {
    SettingsPage(stringResource(R.string.prayer_health_title), actions.onBack, modifier) {
        if (report == null) return@SettingsPage
        item {
            SectionNote(
                stringResource(if (report.isOn) R.string.prayer_health_intro else R.string.prayer_health_nothing_on),
            )
        }
        val checks = report.checks()
        itemsIndexed(checks) { index, check ->
            val isFine = check.problem !in report.problems
            CheckItem(check, report.detail(check, isFine), isFine, index, checks.size, actions.onFix)
        }
        val notes = report.notes()
        if (notes.isNotEmpty()) item { SectionHeader(R.string.prayer_health_notes) }
        itemsIndexed(notes) { index, note -> NoteItem(note, index, notes.size) }
        val advice = report.advice()
        if (advice.isNotEmpty()) {
            item { SectionHeader(R.string.prayer_health_advice) }
            itemsIndexed(advice) { index, line ->
                LinkItem(stringResource(line.title), stringResource(line.detail), index, advice.size, actions.onOpenApp)
            }
            item { SectionNote(stringResource(R.string.prayer_health_names_differ)) }
        }
    }
}

@Composable
private fun CheckItem(
    check: Check,
    detail: String,
    isFine: Boolean,
    index: Int,
    count: Int,
    onFix: (AlertProblem) -> Unit,
) {
    val title = stringResource(check.text.title)
    val buttonBelow = !isFine && LocalDensity.current.fontScale > LARGE_TEXT
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = itemColors(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = { Icon(painterResource(check.icon), contentDescription = null) },
        supportingContent = {
            Column {
                Text(detail)
                if (buttonBelow) FixButton(title, check.fix) { check.problem?.let(onFix) }
            }
        },
        trailingContent = when {
            isFine -> {
                { FineMark(check.fine) }
            }

            buttonBelow -> null

            else -> {
                { FixButton(title, check.fix) { check.problem?.let(onFix) } }
            }
        },
    ) {
        Text(title)
    }
}

@Composable
private fun FixButton(title: String, @StringRes fix: Int, onClick: () -> Unit) {
    val label = stringResource(fix)
    val description = stringResource(R.string.prayer_health_fix, label, title)
    FilledTonalButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = description }) {
        Text(label)
    }
}

@Composable
private fun FineMark(@StringRes label: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.prayer_check_gap)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.prayer_ic_fine),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun NoteItem(note: Note, index: Int, count: Int) {
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = itemColors(),
        leadingContent = { Icon(painterResource(note.icon), contentDescription = null) },
        supportingContent = { Text(stringResource(note.text.detail)) },
    ) {
        Text(stringResource(note.text.title))
    }
}

@Composable
private fun HealthReport.detail(check: Check, isFine: Boolean): String {
    val lost = missed.takeIf { check.problem == AlertProblem.Missed }
    val language = LocalConfiguration.current.locales[0]
    return when {
        lost != null -> {
            val time = clockTime(lost.at.atZone(ZoneId.systemDefault()).toLocalTime())
            stringResource(check.whenWrong, lost.name(), time)
        }

        check.problem == AlertProblem.NoneOn && isFine -> {
            val names = on.sorted().map { prayerName(it) }
            ListFormatter.getInstance(language).format(names)
        }

        check.problem == null -> {
            val names = adhkar.sorted().map { it.set }.distinct().map { stringResource(adhkarSetNameResource(it)) }
            ListFormatter.getInstance(language).format(names)
        }

        else -> stringResource(if (isFine) check.text.detail else check.whenWrong)
    }
}

@Composable
private fun ExpectedAlert.name(): String = when (AlarmKind.entries.find { it.name == kind }) {
    AlarmKind.Adhkar -> stringResource(adhkarSetNameResource(AdhkarReminder.after(prayer).set))
    AlarmKind.EveningUnfinished -> stringResource(adhkarSetNameResource(AdhkarSet.Evening))
    AlarmKind.Sleep -> stringResource(adhkarSetNameResource(AdhkarSet.Sleep))
    AlarmKind.Reminder, AlarmKind.Adhan, AlarmKind.Iqama, null -> prayerName(prayer)
}

private const val LARGE_TEXT = 1.3f

private class Line(@StringRes val title: Int, @StringRes val detail: Int)

private class Note(@DrawableRes val icon: Int, val text: Line)

private class Check(
    val problem: AlertProblem?,
    @DrawableRes val icon: Int,
    val text: Line,
    @StringRes val whenWrong: Int = text.detail,
    @StringRes val fine: Int = R.string.prayer_health_on,
    @StringRes val fix: Int = DesignR.string.designsystem_allow,
)

private fun notifications(problem: AlertProblem, @StringRes whenWrong: Int) = Check(
    problem = problem,
    icon = R.drawable.prayer_ic_notifications,
    text = Line(R.string.prayer_health_notifications, R.string.prayer_health_notifications_detail),
    whenWrong = whenWrong,
)

private fun HealthReport.checks() = listOfNotNull(
    Check(
        problem = AlertProblem.Missed,
        icon = R.drawable.prayer_ic_notifications,
        text = Line(R.string.prayer_health_missed, R.string.prayer_health_missed_detail),
        fix = R.string.prayer_health_open_settings,
    ).takeIf { missed != null },
    Check(
        problem = AlertProblem.NoneOn,
        icon = R.drawable.prayer_ic_mosque,
        text = Line(R.string.prayer_health_prayers, R.string.prayer_health_prayers_off),
        fix = R.string.prayer_health_choose,
    ),
    Check(
        problem = null,
        icon = DesignR.drawable.designsystem_ic_wb_twilight,
        text = Line(R.string.prayer_health_adhkar, R.string.prayer_health_adhkar),
    ).takeIf { adhkar.isNotEmpty() },
    Check(
        problem = AlertProblem.City,
        icon = DesignR.drawable.designsystem_ic_location_on,
        text = Line(R.string.prayer_health_city, R.string.prayer_health_city_missing),
        fix = R.string.prayer_health_choose,
    ).takeIf { AlertProblem.City in problems },
    if (AlertProblem.SomeNotifications in problems) {
        notifications(AlertProblem.SomeNotifications, R.string.prayer_health_some_notifications_off)
    } else {
        notifications(AlertProblem.Notifications, R.string.prayer_health_notifications_off)
    },
    Check(
        problem = AlertProblem.ExactAlarms,
        icon = R.drawable.prayer_ic_alarm,
        text = Line(R.string.prayer_health_alarms, R.string.prayer_health_alarms_detail),
    ),
    Check(
        problem = AlertProblem.Battery,
        icon = R.drawable.prayer_ic_battery,
        text = Line(R.string.prayer_health_battery, R.string.prayer_health_battery_detail),
    ),
    Check(
        problem = AlertProblem.AlarmVolume,
        icon = R.drawable.prayer_ic_volume_up,
        text = Line(R.string.prayer_health_volume, R.string.prayer_health_volume_detail),
        whenWrong = R.string.prayer_health_volume_off,
        fix = R.string.prayer_health_turn_up,
    ).takeIf { isAudible },
    Check(
        problem = AlertProblem.Clock,
        icon = DesignR.drawable.designsystem_ic_location_on,
        text = Line(R.string.prayer_health_clock, R.string.prayer_health_clock_detail),
        whenWrong = R.string.prayer_health_clock_differs,
        fine = R.string.prayer_health_right,
        fix = R.string.prayer_health_change_city,
    ).takeIf { city != null },
)

private fun HealthReport.notes() = listOfNotNull(
    Note(
        icon = R.drawable.prayer_ic_quiet,
        text = Line(R.string.prayer_health_quiet, R.string.prayer_health_quiet_detail),
    ).takeIf { isQuietNow },
    Note(
        icon = DesignR.drawable.designsystem_ic_download,
        text = if (voiceFailed) {
            Line(R.string.prayer_health_voice_failed, R.string.prayer_health_voice_failed_detail)
        } else {
            Line(R.string.prayer_health_voice, R.string.prayer_health_voice_detail)
        },
    ).takeIf { waitsForTheVoice },
)

private fun HealthReport.advice() = listOfNotNull(
    phone.maker?.let { Line(it.phones, it.steps) },
    Line(R.string.prayer_health_unused, R.string.prayer_health_unused_detail).takeIf { phone.pausesUnusedApps },
)

private val PhoneMaker.phones: Int
    get() = when (this) {
        PhoneMaker.Samsung -> R.string.prayer_health_samsung
        PhoneMaker.Xiaomi -> R.string.prayer_health_xiaomi
        PhoneMaker.Huawei -> R.string.prayer_health_huawei
        PhoneMaker.Oppo -> R.string.prayer_health_oppo
        PhoneMaker.Vivo -> R.string.prayer_health_vivo
    }

private val PhoneMaker.steps: Int
    get() = when (this) {
        PhoneMaker.Samsung -> R.string.prayer_health_samsung_steps
        PhoneMaker.Xiaomi -> R.string.prayer_health_xiaomi_steps
        PhoneMaker.Huawei -> R.string.prayer_health_huawei_steps
        PhoneMaker.Oppo -> R.string.prayer_health_oppo_steps
        PhoneMaker.Vivo -> R.string.prayer_health_vivo_steps
    }
