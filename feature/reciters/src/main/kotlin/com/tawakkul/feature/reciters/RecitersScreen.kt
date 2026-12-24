package com.tawakkul.feature.reciters

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ChoiceChips
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.model.TranslationSearchText

@Composable
internal fun RecitersScreen(
    state: RecitersUiState,
    onBack: () -> Unit,
    onChoose: (Recitation) -> Unit,
    onToggleSample: (Recitation) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by rememberSaveable { mutableStateOf(ReciterFilter.All) }
    var search by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = search != null) { search = null }
    Scaffold(
        modifier = modifier,
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.reciters_title),
                onBack = { if (search == null) onBack() else search = null },
                field = search?.let { query -> { ReciterSearchField(query, onQueryChange = { search = it }) } },
                actions = { SearchToggle(open = search != null, onToggle = { search = if (it) "" else null }) },
            )
        },
    ) { padding ->
        if (state is RecitersUiState.Ready) {
            val shown = state.reciters.filter(filter.accepts).named(search.orEmpty())
            Reciters(shown, filter, padding, onFilter = { filter = it }, onChoose, onToggleSample)
        }
    }
}

@Composable
private fun List<ReciterRow>.named(query: String): List<ReciterRow> {
    val named = associateWith { stringResource(it.recitation.reciter) }
    val sought = query.searchable()
    return filter { sought in named.getValue(it).searchable() }
}

private fun String.searchable() = TranslationSearchText.words(this).joinToString(" ")

@Composable
private fun SearchToggle(open: Boolean, onToggle: (Boolean) -> Unit) {
    IconButton(onClick = { onToggle(!open) }) {
        Icon(
            painter = painterResource(
                if (open) DesignR.drawable.designsystem_ic_close else DesignR.drawable.designsystem_ic_search,
            ),
            contentDescription = stringResource(
                if (open) R.string.reciters_close_search else R.string.reciters_search,
            ),
        )
    }
}

@Composable
private fun Reciters(
    reciters: List<ReciterRow>,
    filter: ReciterFilter,
    padding: PaddingValues,
    onFilter: (ReciterFilter) -> Unit,
    onChoose: (Recitation) -> Unit,
    onToggleSample: (Recitation) -> Unit,
) {
    val margin = dimensionResource(R.dimen.reciters_margin)
    Column(Modifier.padding(padding)) {
        ChoiceChips(
            choices = ReciterFilter.entries,
            selected = filter,
            label = ReciterFilter::label,
            onSelect = onFilter,
            modifier = Modifier.padding(horizontal = margin),
        )
        LazyColumn(
            contentPadding = PaddingValues(margin),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier.selectableGroup(),
        ) {
            itemsIndexed(reciters, key = { _, row -> row.recitation }) { index, row ->
                ReciterItem(row, index, reciters.size, { onChoose(row.recitation) }) {
                    onToggleSample(row.recitation)
                }
            }
            item { Note(noteFor(reciters, filter)) }
        }
    }
}

private fun noteFor(reciters: List<ReciterRow>, filter: ReciterFilter) = when {
    reciters.isNotEmpty() -> R.string.reciters_note
    filter == ReciterFilter.Downloaded -> R.string.reciters_none_downloaded
    else -> R.string.reciters_none_found
}

@Composable
private fun Note(text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(dimensionResource(R.dimen.reciters_margin)),
    )
}

@Composable
private fun ReciterItem(row: ReciterRow, index: Int, count: Int, onChoose: () -> Unit, onToggleSample: () -> Unit) {
    SegmentedListItem(
        selected = row.chosen,
        onClick = onChoose,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
        leadingContent = { ReciterCircle(row.chosen) },
        trailingContent = { SampleButton(row, onToggleSample) },
        supportingContent = { Text(recitationFacts(row.recitation, row.savedSurahs)) },
    ) {
        Text(stringResource(row.recitation.reciter))
    }
}

@Composable
private fun SampleButton(row: ReciterRow, onToggle: () -> Unit) {
    val label = if (row.sampling) {
        stringResource(R.string.reciters_stop_sample)
    } else {
        stringResource(
            R.string.reciters_play_sample,
            stringResource(row.recitation.reciter),
            stringResource(row.recitation.style.label),
        )
    }
    FilledIconToggleButton(
        checked = row.sampling,
        onCheckedChange = { onToggle() },
        enabled = row.canSample || row.sampling,
        colors = IconButtonDefaults.filledIconToggleButtonColors(
            containerColor = Color.Transparent,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = Color.Transparent,
        ),
        modifier = Modifier.semantics { contentDescription = label },
    ) {
        Icon(
            painter = painterResource(
                if (row.sampling) DesignR.drawable.designsystem_ic_pause else DesignR.drawable.designsystem_ic_play,
            ),
            contentDescription = null,
        )
    }
}
