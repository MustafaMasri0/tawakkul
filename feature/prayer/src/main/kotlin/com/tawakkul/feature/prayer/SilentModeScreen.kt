package com.tawakkul.feature.prayer

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.QuestionCard
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.SilentMode

@Composable
internal fun SilentModeScreen(state: SilentModeUiState, actions: SilentModeActions, modifier: Modifier = Modifier) {
    SettingsPage(stringResource(R.string.prayer_silent_mode_title), actions.onBack, modifier) {
        when (state) {
            SilentModeUiState.Loading -> Unit

            SilentModeUiState.NoCity -> item { ChooseCityItem(actions.onOpenCity) }

            is SilentModeUiState.Ready -> {
                if (state.isOn && !state.isAllowed) {
                    item {
                        PermissionCard(
                            title = R.string.prayer_silent_mode_permission,
                            body = R.string.prayer_silent_mode_permission_body,
                            onAllow = actions.onAllow,
                        )
                    }
                }
                if (state.isOn && state.mayBeLate) {
                    item {
                        PermissionCard(
                            title = R.string.prayer_silent_mode_late,
                            body = R.string.prayer_silent_mode_late_body,
                            onAllow = actions.onAllowExact,
                        )
                    }
                }
                item {
                    SwitchItem(
                        title = stringResource(R.string.prayer_silent_mode_title),
                        detail = stringResource(R.string.prayer_silent_mode_detail),
                        index = 0,
                        count = if (state.isOn) 2 else 1,
                        checked = state.isOn,
                        onChange = actions.onTurn,
                    )
                }
                if (state.isOn) item { LengthItem(state.minutes, actions.onMinutesChange) }
                item { SectionNote(stringResource(R.string.prayer_silent_mode_when)) }
                item { SectionNote(stringResource(R.string.prayer_silent_mode_what)) }
            }
        }
    }
}

@Composable
private fun PermissionCard(@StringRes title: Int, @StringRes body: Int, onAllow: () -> Unit) {
    QuestionCard(
        title = stringResource(title),
        body = stringResource(body),
        modifier = Modifier.padding(bottom = dimensionResource(R.dimen.prayer_margin)),
    ) {
        Button(onClick = onAllow) { Text(stringResource(DesignR.string.designsystem_allow)) }
    }
}

@Composable
private fun LengthItem(minutes: Int, onChange: (Int) -> Unit) {
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
        colors = itemColors(),
        trailingContent = {
            Stepper(
                value = stringResource(DesignR.string.designsystem_minutes, localizedNumber(minutes)),
                lower = StepperButton(
                    label = stringResource(R.string.prayer_silent_mode_shorter),
                    enabled = minutes > SilentMode.Range.first,
                    onClick = { onChange(minutes - SilentMode.STEP) },
                ),
                higher = StepperButton(
                    label = stringResource(R.string.prayer_silent_mode_longer),
                    enabled = minutes < SilentMode.Range.last,
                    onClick = { onChange(minutes + SilentMode.STEP) },
                ),
            )
        },
    ) {
        Text(stringResource(R.string.prayer_silent_mode_length))
    }
}
