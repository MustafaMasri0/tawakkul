package com.tawakkul.feature.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.data.LocationSearch

@Composable
internal fun NoCityCard(
    location: LocationSearch,
    onUseLocation: () -> Unit,
    onChooseCity: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.hub_button_gap)),
            modifier = Modifier.padding(dimensionResource(R.dimen.hub_card_padding)),
        ) {
            Text(
                text = stringResource(R.string.hub_no_city_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(location.message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.hub_button_gap)),
                modifier = Modifier.padding(top = dimensionResource(R.dimen.hub_button_gap)),
            ) {
                Button(onClick = onUseLocation, enabled = location != LocationSearch.Searching) {
                    Text(stringResource(R.string.hub_use_location))
                }
                FilledTonalButton(onClick = onChooseCity) {
                    Text(stringResource(R.string.hub_choose_city))
                }
            }
        }
    }
}

private val LocationSearch.message: Int
    get() = when (this) {
        LocationSearch.Idle -> R.string.hub_no_city_body
        LocationSearch.Searching -> R.string.hub_locating
        LocationSearch.Refused -> R.string.hub_location_refused
        LocationSearch.NotFound -> R.string.hub_location_not_found
    }
