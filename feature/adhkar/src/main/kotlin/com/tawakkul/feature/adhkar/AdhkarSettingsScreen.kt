package com.tawakkul.feature.adhkar

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.QuestionCard
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.TextSizeControl
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.AdhkarTextSize
import com.tawakkul.core.model.Prayer
import java.time.LocalTime

internal class AdhkarSettingsActions(
    val onBack: () -> Unit = {},
    val onReminderChange: (AdhkarReminder, Boolean) -> Unit = { _, _ -> },
    val onSettingsChange: ((AdhkarSettings) -> AdhkarSettings) -> Unit = {},
    val onAllowNotifications: () -> Unit = {},
    val onChooseCity: () -> Unit = {},
)

@Composable
internal fun AdhkarSettingsScreen(
    state: AdhkarSettingsUiState,
    actions: AdhkarSettingsActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { ScreenTopBar(title = stringResource(R.string.adhkar_title), onBack = actions.onBack) },
    ) { padding ->
        if (state is AdhkarSettingsUiState.Ready) {
            Column(
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(horizontal = dimensionResource(R.dimen.adhkar_margin))
                    .padding(bottom = dimensionResource(R.dimen.adhkar_page_bottom)),
            ) {
                if (state.isBlocked) {
                    QuestionCard(
                        title = stringResource(R.string.adhkar_notifications_off),
                        body = stringResource(R.string.adhkar_notifications_off_body),
                    ) {
                        Button(onClick = actions.onAllowNotifications) {
                            Text(stringResource(DesignR.string.designsystem_allow))
                        }
                    }
                }
                Reminders(state, actions)
                SectionTitle(R.string.adhkar_while_saying)
                SwitchRow(
                    title = stringResource(R.string.adhkar_vibration),
                    detail = stringResource(R.string.adhkar_vibration_detail),
                    checked = state.settings.vibration,
                    onCheckedChange = { on -> actions.onSettingsChange { it.copy(vibration = on) } },
                )
                SectionTitle(DesignR.string.designsystem_text_size)
                TextSizeControl(
                    size = state.settings.textSize,
                    sizes = AdhkarTextSize.sizes,
                    onSizeChange = { size -> actions.onSettingsChange { it.copy(textSize = size) } },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Reminders(state: AdhkarSettingsUiState.Ready, actions: AdhkarSettingsActions) {
    var picksTime by rememberSaveable { mutableStateOf(false) }
    val remindsToSleep = AdhkarReminder.Sleep in state.reminders
    SectionTitle(R.string.adhkar_reminders)
    if (!state.hasCity) {
        QuestionCard(
            title = stringResource(R.string.adhkar_needs_city),
            body = stringResource(R.string.adhkar_needs_city_body),
            modifier = Modifier.padding(bottom = dimensionResource(R.dimen.adhkar_gap)),
        ) {
            Button(onClick = actions.onChooseCity) { Text(stringResource(R.string.adhkar_choose_city)) }
        }
    }
    val rows = AdhkarReminder.entries.size + if (remindsToSleep) 1 else 0
    AdhkarReminder.entries.forEachIndexed { index, reminder ->
        SwitchRow(
            title = stringResource(reminder.set.title),
            detail = reminder.time(),
            checked = reminder in state.reminders,
            onCheckedChange = { actions.onReminderChange(reminder, it) },
            index = index,
            count = rows,
        )
    }
    if (remindsToSleep) {
        SegmentedListItem(
            onClick = { picksTime = true },
            shapes = ListItemDefaults.segmentedShapes(index = rows - 1, count = rows),
            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            trailingContent = { Text(clockTime(state.settings.sleepTime)) },
        ) { Text(stringResource(R.string.adhkar_sleep_reminder_time)) }
    }
    if (picksTime) {
        SleepTimeDialog(
            initial = state.settings.sleepTime,
            onDismiss = { picksTime = false },
            onConfirm = { time ->
                picksTime = false
                actions.onSettingsChange { it.copy(sleepTime = time) }
            },
        )
    }
}

@Composable
private fun AdhkarReminder.time(): String = when (this) {
    AdhkarReminder.Morning -> stringResource(R.string.adhkar_after, prayerName(Prayer.Fajr))
    AdhkarReminder.Evening -> stringResource(R.string.adhkar_after, prayerName(Prayer.Asr))
    AdhkarReminder.AfterDhuhr -> stringResource(R.string.adhkar_after, prayerName(Prayer.Dhuhr))
    AdhkarReminder.AfterMaghrib -> stringResource(R.string.adhkar_after, prayerName(Prayer.Maghrib))
    AdhkarReminder.AfterIsha -> stringResource(R.string.adhkar_after, prayerName(Prayer.Isha))
    AdhkarReminder.EveningUnfinished -> stringResource(R.string.adhkar_unfinished_time)
    AdhkarReminder.Sleep -> stringResource(R.string.adhkar_every_night)
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(
                start = dimensionResource(R.dimen.adhkar_margin),
                top = dimensionResource(R.dimen.adhkar_card_padding),
                bottom = dimensionResource(R.dimen.adhkar_section_bottom),
            )
            .semantics { heading() },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SwitchRow(
    title: String,
    detail: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    index: Int = 0,
    count: Int = 1,
) {
    val colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        shapes = shapes.copy(selectedShape = shapes.shape),
        colors = colors.copy(
            selectedContainerColor = colors.containerColor,
            selectedContentColor = colors.contentColor,
            selectedSupportingContentColor = colors.supportingContentColor,
        ),
        supportingContent = { Text(detail) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    ) { Text(title) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepTimeDialog(initial: LocalTime, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    val picker = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.adhkar_sleep_reminder_time)) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(picker.hour, picker.minute)) }) {
                Text(stringResource(R.string.adhkar_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.adhkar_cancel)) } },
    ) { TimePicker(state = picker) }
}
