package com.tawakkul.feature.reciters

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.localizedSize

@Composable
internal fun DownloadsScreen(
    state: DownloadsUiState,
    onBack: () -> Unit,
    onChangeReciter: () -> Unit,
    onOpen: (Recitation) -> Unit,
    onWordHighlightChange: (Boolean) -> Unit,
    onMobileDataChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { ScreenTopBar(title = stringResource(R.string.reciters_downloads_title), onBack = onBack) },
    ) { padding ->
        if (state !is DownloadsUiState.Ready) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(dimensionResource(R.dimen.reciters_margin)),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier.padding(padding),
        ) {
            item { ChosenReciter(state.chosen, onChangeReciter) }
            item {
                SettingSwitch(
                    title = R.string.reciters_word_highlight,
                    detail = R.string.reciters_word_highlight_detail,
                    index = 1,
                    checked = state.wordHighlight,
                    onChange = onWordHighlightChange,
                )
            }
            item {
                SettingSwitch(
                    title = R.string.reciters_mobile_data,
                    detail = R.string.reciters_mobile_data_detail,
                    index = 2,
                    checked = state.onMobileData,
                    onChange = onMobileDataChange,
                )
            }
            item { DownloadsHeader(state.bytes) }
            itemsIndexed(state.reciters, key = { _, saved -> saved.recitation }) { index, saved ->
                SavedReciter(saved, index, state.reciters.size) { onOpen(saved.recitation) }
            }
        }
    }
}

@Composable
private fun ChosenReciter(recitation: Recitation, onChange: () -> Unit) {
    SegmentedListItem(
        onClick = onChange,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = SETTINGS),
        colors = itemColors(),
        overlineContent = { Text(stringResource(R.string.reciters_title)) },
        leadingContent = { ReciterCircle(chosen = false) },
        trailingContent = { Chevron() },
        supportingContent = { Text(stringResource(recitation.style.label)) },
    ) {
        Text(stringResource(recitation.reciter))
    }
}

@Composable
private fun SettingSwitch(
    @StringRes title: Int,
    @StringRes detail: Int,
    index: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onChange,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = SETTINGS),
        colors = itemColors(),
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        supportingContent = { Text(stringResource(detail)) },
    ) {
        Text(stringResource(title))
    }
}

@Composable
private fun DownloadsHeader(bytes: Long) {
    val margin = dimensionResource(R.dimen.reciters_margin)
    val used = stringResource(R.string.reciters_space_used, localizedSize(bytes))
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.reciters_downloads_section),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = margin, end = margin, top = margin)
                .semantics { heading() },
        )
        Text(
            text = used,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = margin)
                .padding(bottom = dimensionResource(R.dimen.reciters_gap)),
        )
    }
}

@Composable
private fun SavedReciter(saved: SavedRecitation, index: Int, count: Int, onOpen: () -> Unit) {
    SegmentedListItem(
        onClick = onOpen,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = itemColors(),
        trailingContent = { if (saved.bytes > 0) Text(localizedSize(saved.bytes)) else Chevron() },
        supportingContent = { Text(recitationFacts(saved.recitation, saved.savedSurahs)) },
    ) {
        Text(stringResource(saved.recitation.reciter))
    }
}

@Composable
private fun Chevron() {
    Icon(painter = painterResource(DesignR.drawable.designsystem_ic_chevron_right), contentDescription = null)
}

@Composable
internal fun itemColors(): ListItemColors =
    ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

private const val SETTINGS = 3
