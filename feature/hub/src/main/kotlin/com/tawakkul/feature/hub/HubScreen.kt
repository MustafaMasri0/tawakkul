package com.tawakkul.feature.hub

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.quran.surahName

@Composable
internal fun HubScreen(state: HubUiState, actions: HubActions, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.hub_title),
                onBack = actions.onBack,
                actions = {
                    IconButton(onClick = actions.onOpenSettings) {
                        Icon(
                            painter = painterResource(R.drawable.hub_ic_settings),
                            contentDescription = stringResource(R.string.hub_settings),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state is HubUiState.Ready) {
            Column(
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.hub_segment_gap)),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(
                        start = dimensionResource(R.dimen.hub_margin),
                        top = dimensionResource(R.dimen.hub_top),
                        end = dimensionResource(R.dimen.hub_margin),
                        bottom = dimensionResource(R.dimen.hub_bottom),
                    ),
            ) {
                when (val times = state.prayerTimes) {
                    PrayerTimes.NoPlace -> NoCityCard(state.location, actions.onUseLocation, actions.onChooseCity)

                    is PrayerTimes.Ready -> {
                        AlertsCard(state.alerts, actions)
                        NowCard(times, onChangeCity = actions.onChooseCity)
                        PrayerList(
                            times,
                            state.alerts.on,
                            actions.onOpenAlerts,
                            links = { PrayerLinks(actions.onOpenQibla, actions.onOpenMonth) },
                        )
                    }
                }
                state.reading?.let {
                    SectionTitle(R.string.hub_quran)
                    ContinueReading(it, actions.onContinueReading)
                }
                SectionTitle(R.string.hub_explore)
                LinkRow(
                    icon = R.drawable.hub_ic_front_hand,
                    title = R.string.hub_adhkar,
                    detail = stringResource(R.string.hub_adhkar_detail),
                    onClick = actions.onOpenAdhkar,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(
                start = dimensionResource(R.dimen.hub_section_start),
                top = dimensionResource(R.dimen.hub_section_top),
                bottom = dimensionResource(R.dimen.hub_section_bottom),
            )
            .semantics { heading() },
    )
}

@Composable
private fun ContinueReading(place: ReadingPlace, onClick: () -> Unit) {
    LinkRow(
        icon = R.drawable.hub_ic_auto_stories,
        title = R.string.hub_continue_reading,
        detail = stringResource(
            R.string.hub_reading_place,
            surahName(place.surah),
            localizedNumber(place.ayah),
            localizedNumber(place.page),
        ),
        onClick = onClick,
    )
}

@Composable
private fun LinkRow(@DrawableRes icon: Int, @StringRes title: Int, detail: String, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        trailingContent = {
            Icon(painterResource(DesignR.drawable.designsystem_ic_chevron_right), contentDescription = null)
        },
        supportingContent = { Text(detail) },
    ) {
        Text(stringResource(title))
    }
}
