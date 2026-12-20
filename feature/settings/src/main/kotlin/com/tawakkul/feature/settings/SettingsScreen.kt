package com.tawakkul.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.navigation.SettingsRoute

fun EntryProviderScope<NavKey>.settingsEntry(onBack: () -> Unit) {
    entry<SettingsRoute> {
        val viewModel = hiltViewModel<SettingsViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        SettingsScreen(
            state = state,
            onBack = onBack,
            onKeepScreenOnChange = viewModel::onKeepScreenOnChange,
            onVolumeKeysTurnPagesChange = viewModel::onVolumeKeysTurnPagesChange,
        )
    }
}

private data class Credit(@StringRes val title: Int, @StringRes val detail: Int)

private val Credits = listOf(
    Credit(R.string.settings_credit_mushaf_title, R.string.settings_credit_mushaf_detail),
    Credit(R.string.settings_credit_data_title, R.string.settings_credit_data_detail),
    Credit(R.string.settings_credit_translations_title, R.string.settings_credit_translations_detail),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onVolumeKeysTurnPagesChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(DesignR.drawable.designsystem_ic_arrow_back),
                            contentDescription = stringResource(DesignR.string.designsystem_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(contentPadding = padding) {
            if (state is SettingsUiState.Ready) {
                item { SectionHeader(R.string.settings_reading_title) }
                item {
                    SwitchItem(
                        title = R.string.settings_keep_screen_on,
                        detail = R.string.settings_keep_screen_on_detail,
                        checked = state.reading.keepScreenOn,
                        onCheckedChange = onKeepScreenOnChange,
                    )
                }
                item {
                    SwitchItem(
                        title = R.string.settings_volume_keys,
                        detail = R.string.settings_volume_keys_detail,
                        checked = state.reading.volumeKeysTurnPages,
                        onCheckedChange = onVolumeKeysTurnPagesChange,
                    )
                }
            }
            item { SectionHeader(R.string.settings_about_title) }
            items(Credits) { credit ->
                ListItem(supportingContent = { Text(stringResource(credit.detail)) }) {
                    Text(stringResource(credit.title))
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(dimensionResource(R.dimen.settings_section_header_padding))
            .semantics { heading() },
    )
}

@Composable
private fun SwitchItem(
    @StringRes title: Int,
    @StringRes detail: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        supportingContent = { Text(stringResource(detail)) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
    ) {
        Text(stringResource(title))
    }
}
