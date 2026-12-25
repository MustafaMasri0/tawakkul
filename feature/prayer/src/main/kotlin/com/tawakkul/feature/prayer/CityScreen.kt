package com.tawakkul.feature.prayer

import android.icu.text.DisplayContext
import android.icu.text.LocaleDisplayNames
import android.icu.util.ULocale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.data.LocationSearch
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.designsystem.component.rememberLocationRequest
import com.tawakkul.core.navigation.CityRoute
import com.tawakkul.core.navigation.panelEntry
import com.tawakkul.core.prayertimes.City
import java.util.Locale

fun EntryProviderScope<NavKey>.cityEntry(onBack: () -> Unit) {
    panelEntry<CityRoute> {
        val viewModel = hiltViewModel<CityViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val leave by rememberUpdatedState(onBack)
        LaunchedEffect(state.done) { if (state.done) leave() }
        CityScreen(
            state = state,
            actions = CityActions(
                onBack = onBack,
                onQueryChange = viewModel::onQueryChange,
                onUseLocation = rememberLocationRequest(viewModel::onLocationAnswer),
                onChoose = viewModel::onChoose,
            ),
        )
    }
}

@Immutable
internal data class CityActions(
    val onBack: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onUseLocation: () -> Unit = {},
    val onChoose: (City) -> Unit = {},
)

@Composable
internal fun CityScreen(state: CityUiState, actions: CityActions, modifier: Modifier = Modifier) {
    val margin = dimensionResource(R.dimen.prayer_margin)
    val results = state.results
    Scaffold(
        modifier = modifier,
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.prayer_choose_city),
                onBack = actions.onBack,
                field = { CityField(state.query, actions.onQueryChange) },
                actions = { if (state.query.isNotEmpty()) ClearButton { actions.onQueryChange("") } },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(margin),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier.padding(padding).consumeWindowInsets(padding).imePadding(),
        ) {
            when {
                results == null -> item { UseLocationItem(state.location, actions.onUseLocation) }

                results.isEmpty() -> item { NoCityFound() }

                else -> itemsIndexed(results) { index, city ->
                    CityItem(city, index, results.size, onClick = { actions.onChoose(city) })
                }
            }
        }
    }
}

@Composable
private fun CityField(query: String, onQueryChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val label = stringResource(R.string.prayer_choose_city)
    LaunchedEffect(focus) { focus.requestFocus() }
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(label) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = label },
    )
}

@Composable
private fun ClearButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(DesignR.drawable.designsystem_ic_close),
            contentDescription = stringResource(R.string.prayer_clear),
        )
    }
}

@Composable
private fun UseLocationItem(location: LocationSearch, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        enabled = location != LocationSearch.Searching,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = {
            Icon(painterResource(DesignR.drawable.designsystem_ic_location_on), contentDescription = null)
        },
        supportingContent = {
            Text(stringResource(location.message), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        },
    ) {
        Text(stringResource(R.string.prayer_use_location))
    }
}

private val LocationSearch.message: Int
    get() = when (this) {
        LocationSearch.Idle -> R.string.prayer_use_location_detail
        LocationSearch.Searching -> R.string.prayer_locating
        LocationSearch.Refused -> R.string.prayer_location_refused
        LocationSearch.NotFound -> R.string.prayer_location_not_found
    }

@Composable
private fun CityItem(city: City, index: Int, count: Int, onClick: () -> Unit) {
    val area = area(city, LocalConfiguration.current.locales[0])
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        supportingContent = area?.let { { Text(it) } },
    ) {
        Text(city.name(isArabicUi()))
    }
}

@Composable
private fun area(city: City, locale: Locale): String? {
    val names = remember(locale) {
        LocaleDisplayNames.getInstance(ULocale.forLocale(locale), DisplayContext.LENGTH_SHORT)
    }
    val country = city.country.takeIf(String::isNotEmpty)?.let(names::regionDisplayName)
    return when {
        country == null -> null
        city.region.isEmpty() -> country
        else -> stringResource(R.string.prayer_city_area, city.region, country)
    }
}

@Composable
private fun NoCityFound() {
    Text(
        text = stringResource(R.string.prayer_no_city),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(dimensionResource(R.dimen.prayer_margin)),
    )
}
