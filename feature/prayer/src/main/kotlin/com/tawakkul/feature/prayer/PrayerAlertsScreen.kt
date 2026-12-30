package com.tawakkul.feature.prayer

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ConnectedGroup
import com.tawakkul.core.designsystem.component.LateAlertsCard
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.adhkarSetNameResource
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound

@Composable
internal fun PrayerAlertsScreen(
    state: PrayerAlertsUiState,
    actions: PrayerAlertsActions,
    modifier: Modifier = Modifier,
) {
    val times = (state as? PrayerAlertsUiState.Ready)?.times
    val name = prayerName(state.prayer, times?.isJumuah == true)
    Scaffold(
        modifier = modifier,
        topBar = {
            ScreenTopBar(
                title = name,
                onBack = actions.onBack,
                field = times?.let { { NameAndTimes(name, it) } },
            )
        },
    ) { padding ->
        if (state is PrayerAlertsUiState.Ready) {
            Column(
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(horizontal = dimensionResource(R.dimen.prayer_margin))
                    .padding(bottom = dimensionResource(R.dimen.prayer_bottom)),
            ) {
                if (state.mayBeLate) LateAlertsCard()
                SectionTitle(R.string.prayer_alerts_at_the_time)
                SoundGroup(state.alerts.sound, actions.onSoundChange)
                AtTheTime(state, actions)
                SectionTitle(R.string.prayer_alerts_iqama)
                IqamaRows(state, actions)
                SectionTitle(R.string.prayer_alerts_after)
                SwitchItem(
                    title = adhkarSetNameResource(AdhkarReminder.after(state.prayer).set),
                    detail = R.string.prayer_alerts_after_detail,
                    checked = state.remindsOfAdhkar,
                    onCheckedChange = actions.onAdhkarReminderChange,
                )
            }
        }
    }
}

@Composable
private fun NameAndTimes(name: String, times: AlertTimes) {
    val adhan = clockTime(times.adhan)
    val second = times.khutbah ?: times.iqama
    Column {
        Text(name)
        Text(
            text = when {
                second == null -> stringResource(R.string.prayer_alerts_adhan, adhan)

                times.khutbah != null ->
                    stringResource(R.string.prayer_alerts_adhan_khutbah, adhan, clockTime(second))

                else -> stringResource(R.string.prayer_alerts_adhan_iqama, adhan, clockTime(second))
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun SectionTitle(@StringRes title: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(
                start = dimensionResource(R.dimen.prayer_margin),
                top = dimensionResource(R.dimen.prayer_section_top),
                bottom = dimensionResource(R.dimen.prayer_section_bottom),
            )
            .semantics { heading() },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SoundGroup(selected: PrayerSound, onSelect: (PrayerSound) -> Unit) {
    ConnectedGroup(
        options = PrayerSound.entries,
        selected = selected,
        onSelect = onSelect,
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Text(
            text = stringResource(it.label),
            autoSize = TextAutoSize.StepBased(maxFontSize = LocalTextStyle.current.fontSize),
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
    Text(
        text = stringResource(selected.detail),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(
                horizontal = dimensionResource(R.dimen.prayer_margin),
                vertical = dimensionResource(R.dimen.prayer_group_gap),
            )
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun AtTheTime(state: PrayerAlertsUiState.Ready, actions: PrayerAlertsActions) {
    val minutes = state.alerts.reminderMinutes
    val rows = buildList<@Composable (Int, Int) -> Unit> {
        if (state.alerts.isAudible) {
            add { index, count -> VoiceItem(state, index, count, actions.onOpenVoices, actions.onToggleSample) }
            add { index, count ->
                SwitchItem(
                    title = R.string.prayer_alerts_on_silent,
                    detail = R.string.prayer_alerts_on_silent_detail,
                    checked = state.alerts.playsOnSilent,
                    onCheckedChange = actions.onPlayOnSilentChange,
                    index = index,
                    count = count,
                )
            }
        }
        add { index, count ->
            SwitchItem(
                title = R.string.prayer_alerts_reminder,
                detail = null,
                checked = minutes != null,
                onCheckedChange = actions.onReminderChange,
                index = index,
                count = count,
            )
        }
        if (minutes != null) {
            add { index, count -> MinutesItem(minutes, index, count, actions.onReminderMinutesChange) }
        }
    }
    rows.forEachIndexed { index, row -> row(index, rows.size) }
}

@Composable
private fun IqamaRows(state: PrayerAlertsUiState.Ready, actions: PrayerAlertsActions) {
    val before = if (state.times.hasIqama) 1 else 0
    val count = before + 2
    if (state.times.hasIqama) {
        SwitchItem(
            title = R.string.prayer_alerts_iqama_reminder,
            detail = R.string.prayer_alerts_iqama_reminder_detail,
            checked = state.alerts.iqamaReminder,
            onCheckedChange = actions.onIqamaReminderChange,
            index = 0,
            count = count,
        )
    }
    LinkItem(
        title = stringResource(R.string.prayer_use_mosque),
        detail = stringResource(R.string.prayer_alerts_mosque_detail),
        index = before,
        count = count,
        onClick = actions.onOpenIqama,
    )
    LinkItem(
        title = stringResource(R.string.prayer_adjust_title),
        detail = stringResource(R.string.prayer_alerts_adjust_detail),
        index = before + 1,
        count = count,
        onClick = actions.onOpenCalculation,
    )
}

@Composable
private fun VoiceItem(
    state: PrayerAlertsUiState.Ready,
    index: Int,
    count: Int,
    onOpen: () -> Unit,
    onToggleSample: () -> Unit,
) {
    SegmentedListItem(
        onClick = onOpen,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = itemColors(),
        supportingContent = { VoiceDetail(stringResource(state.muezzin.label), state.sample.hasFailed) },
        trailingContent = { SampleButton(state.muezzin, state.sample, onToggleSample) },
    ) { Text(stringResource(voiceTitle(state.prayer))) }
}

@StringRes
internal fun voiceTitle(prayer: Prayer) =
    if (prayer == Prayer.Fajr) R.string.prayer_alerts_fajr_voice else R.string.prayer_alerts_voice

@Composable
private fun SwitchItem(
    @StringRes title: Int,
    @StringRes detail: Int?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            selectedContentColor = MaterialTheme.colorScheme.onSurface,
            selectedSupportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        supportingContent = detail?.let { { Text(stringResource(it)) } },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    ) { Text(stringResource(title)) }
}

@Composable
private fun MinutesItem(minutes: Int, index: Int, count: Int, onChange: (Int) -> Unit) {
    val step = PrayerAlerts.REMINDER_STEP
    val length = stringResource(DesignR.string.designsystem_minutes, localizedNumber(minutes))
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = itemColors(),
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.prayer_control_gap)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton(
                    button = StepperButton(
                        label = stringResource(R.string.prayer_alerts_later),
                        enabled = minutes > PrayerAlerts.ReminderRange.first,
                        onClick = { onChange(minutes - step) },
                    ),
                    icon = R.drawable.prayer_ic_remove,
                )
                StepButton(
                    button = StepperButton(
                        label = stringResource(R.string.prayer_alerts_earlier),
                        enabled = minutes < PrayerAlerts.ReminderRange.last,
                        onClick = { onChange(minutes + step) },
                    ),
                    icon = R.drawable.prayer_ic_add,
                )
            }
        },
    ) {
        Text(
            text = stringResource(R.string.prayer_alerts_reminder_time, length),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private val PrayerSound.label: Int
    get() = when (this) {
        PrayerSound.Off -> R.string.prayer_alerts_off
        PrayerSound.Silent -> R.string.prayer_alerts_silent
        PrayerSound.Short -> R.string.prayer_alerts_short
        PrayerSound.Adhan -> R.string.prayer_alerts_full
    }

private val PrayerSound.detail: Int
    get() = when (this) {
        PrayerSound.Off -> R.string.prayer_alerts_off_detail
        PrayerSound.Silent -> R.string.prayer_alerts_silent_detail
        PrayerSound.Short -> R.string.prayer_alerts_short_detail
        PrayerSound.Adhan -> R.string.prayer_alerts_full_detail
    }
