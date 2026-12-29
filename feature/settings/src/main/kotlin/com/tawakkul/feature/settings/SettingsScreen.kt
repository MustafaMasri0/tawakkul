package com.tawakkul.feature.settings

import android.icu.text.ListFormatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.asrName
import com.tawakkul.core.designsystem.component.countryName
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.methodName
import com.tawakkul.core.designsystem.component.rememberNotificationRequest
import com.tawakkul.core.navigation.AdhkarSettingsRoute
import com.tawakkul.core.navigation.AlertHealthRoute
import com.tawakkul.core.navigation.CalculationRoute
import com.tawakkul.core.navigation.DownloadsRoute
import com.tawakkul.core.navigation.IqamaRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.SettingsRoute
import com.tawakkul.core.navigation.SilentModeRoute
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.settingsEntry(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<SettingsRoute> {
        val viewModel = hiltViewModel<SettingsViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val askForNotifications = rememberNotificationRequest()
        LifecycleResumeEffect(viewModel) {
            viewModel.onShown()
            onPauseOrDispose {}
        }
        SettingsScreen(
            state = state,
            onBack = onBack,
            onKeepScreenOnChange = viewModel::onKeepScreenOnChange,
            onVolumeKeysTurnPagesChange = viewModel::onVolumeKeysTurnPagesChange,
            onOpenDownloads = { navigator.navigate(DownloadsRoute) },
            onOpenCalculation = { navigator.navigate(CalculationRoute) },
            onOpenIqama = { navigator.navigate(IqamaRoute) },
            onOpenAdhkar = { navigator.navigate(AdhkarSettingsRoute) },
            alerts = AlertActions(
                onOpenSilentMode = { navigator.navigate(SilentModeRoute) },
                onCountdownChange = {
                    if (it) askForNotifications()
                    viewModel.onCountdownChange(it)
                },
                onOpenHealth = { navigator.navigate(AlertHealthRoute) },
            ),
        )
    }
}

internal class AlertActions(
    val onOpenSilentMode: () -> Unit = {},
    val onCountdownChange: (Boolean) -> Unit = {},
    val onOpenHealth: () -> Unit = {},
)

private data class Credit(@StringRes val title: Int, @StringRes val detail: Int)

private val Credits = listOf(
    Credit(R.string.settings_credit_mushaf_title, R.string.settings_credit_mushaf_detail),
    Credit(R.string.settings_credit_data_title, R.string.settings_credit_data_detail),
    Credit(R.string.settings_credit_translations_title, R.string.settings_credit_translations_detail),
    Credit(R.string.settings_credit_adhkar_title, R.string.settings_credit_adhkar_detail),
    Credit(R.string.settings_credit_prayer_title, R.string.settings_credit_prayer_detail),
    Credit(R.string.settings_credit_adhan_title, R.string.settings_credit_adhan_detail),
    Credit(R.string.settings_credit_cities_title, R.string.settings_credit_cities_detail),
)

@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onVolumeKeysTurnPagesChange: (Boolean) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenCalculation: () -> Unit,
    onOpenIqama: () -> Unit,
    onOpenAdhkar: () -> Unit,
    alerts: AlertActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { ScreenTopBar(title = stringResource(R.string.settings_settings_title), onBack = onBack) },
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
                item { SectionHeader(R.string.settings_listening_title) }
                item { RecitersItem(state.recitation, state.savedSurahs, onOpenDownloads) }
                item { SectionHeader(R.string.settings_prayer_title) }
                item { LinkItem(R.string.settings_calculation, calculationDetail(state.prayer), onOpenCalculation) }
                item { LinkItem(R.string.settings_iqama, iqamaDetail(state.prayer), onOpenIqama) }
                alertItems(state.alerts, alerts)
                item { SectionHeader(R.string.settings_adhkar_title) }
                item {
                    LinkItem(R.string.settings_adhkar, stringResource(R.string.settings_adhkar_detail), onOpenAdhkar)
                }
            }
            item { SectionHeader(R.string.settings_about_title) }
            items(Credits) { credit ->
                ListItem(supportingContent = { Text(stringResource(credit.detail)) }) {
                    Text(stringResource(credit.title))
                }
            }
            item {
                ListItem(
                    supportingContent = {
                        Text(stringResource(R.string.settings_credit_recitations_detail, reciterNames()))
                    },
                ) {
                    Text(stringResource(R.string.settings_credit_recitations_title))
                }
            }
        }
    }
}

private fun LazyListScope.alertItems(alerts: AlertSummary, actions: AlertActions) {
    item {
        LinkItem(R.string.settings_silent_mode, silentModeDetail(alerts), actions.onOpenSilentMode)
    }
    item {
        SwitchItem(
            title = R.string.settings_countdown,
            detail = R.string.settings_countdown_detail,
            checked = alerts.showsCountdown,
            onCheckedChange = actions.onCountdownChange,
        )
    }
    item {
        LinkItem(R.string.settings_health, stringResource(alerts.health.label), actions.onOpenHealth)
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
private fun RecitersItem(recitation: Recitation, savedSurahs: Int, onOpen: () -> Unit) {
    val name = stringResource(recitation.reciter)
    val detail = if (savedSurahs == 0) {
        name
    } else {
        stringResource(
            R.string.settings_reciter_downloads,
            name,
            localizedNumber(savedSurahs),
            localizedNumber(SURAHS),
        )
    }
    LinkItem(R.string.settings_reciters, detail, onOpen)
}

@Composable
private fun LinkItem(@StringRes title: Int, detail: String, onOpen: () -> Unit) {
    ListItem(
        onClick = onOpen,
        supportingContent = { Text(detail) },
        trailingContent = {
            Icon(painter = painterResource(DesignR.drawable.designsystem_ic_chevron_right), contentDescription = null)
        },
    ) {
        Text(stringResource(title))
    }
}

@Composable
private fun calculationDetail(prayer: PrayerSummary?): String = if (prayer == null) {
    stringResource(R.string.settings_no_city)
} else {
    stringResource(
        R.string.settings_calculation_detail,
        prayer.city.name(isArabicUi()),
        methodName(prayer.calculation.method),
        asrName(prayer.calculation.asr),
    )
}

@Composable
private fun iqamaDetail(prayer: PrayerSummary?): String {
    val country = prayer?.city?.country.orEmpty()
    return when {
        prayer == null -> stringResource(R.string.settings_no_city)
        prayer.iqama == IqamaOrigin.Mosque -> stringResource(R.string.settings_iqama_mosque)
        country.isEmpty() -> stringResource(R.string.settings_iqama_none)
        prayer.iqama == IqamaOrigin.Country -> stringResource(R.string.settings_iqama_country, countryName(country))
        else -> stringResource(R.string.settings_iqama_none_in, countryName(country))
    }
}

@Composable
private fun silentModeDetail(alerts: AlertSummary): String = when {
    alerts.silentMinutes == null -> stringResource(R.string.settings_silent_mode_off)
    !alerts.maySilence -> stringResource(R.string.settings_silent_mode_not_allowed)
    else -> stringResource(DesignR.string.designsystem_minutes, localizedNumber(alerts.silentMinutes))
}

private val AlertsHealth.label: Int
    get() = when (this) {
        AlertsHealth.NothingOn -> R.string.settings_health_nothing_on
        AlertsHealth.OnlyAdhkar -> R.string.settings_health_only_adhkar
        AlertsHealth.Fine -> R.string.settings_health_fine
        AlertsHealth.Quiet -> R.string.settings_health_quiet
        AlertsHealth.Blocked -> R.string.settings_health_blocked
    }

@Composable
private fun reciterNames(): String {
    val names = Recitation.entries.map { it.reciter }.distinct().map { stringResource(it) }
    return ListFormatter.getInstance(LocalConfiguration.current.locales[0]).format(names)
}

private const val SURAHS = 114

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
