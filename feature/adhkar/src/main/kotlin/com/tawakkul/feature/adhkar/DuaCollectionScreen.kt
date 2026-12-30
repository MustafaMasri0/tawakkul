package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.DuaCollection
import com.tawakkul.core.model.Duas

@Composable
internal fun DuaCollectionsScreen(onOpen: (DuaCollection) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = { ScreenTopBar(title = stringResource(R.string.adhkar_duas), onBack = onBack) },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_segment_gap)),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = dimensionResource(R.dimen.adhkar_margin))
                .padding(
                    top = dimensionResource(R.dimen.adhkar_gap),
                    bottom = dimensionResource(R.dimen.adhkar_page_bottom),
                ),
        ) {
            DuaCollection.entries.forEachIndexed { index, collection ->
                val count = Duas.count(collection)
                LinkRow(
                    title = stringResource(collection.title),
                    detail = pluralStringResource(R.plurals.adhkar_dua_count, count, localizedNumber(count)),
                    icon = collection.icon,
                    index = index,
                    count = DuaCollection.entries.size,
                    onClick = { onOpen(collection) },
                )
            }
        }
    }
}

@Composable
internal fun DuaCollectionScreen(
    state: DuaCollectionUiState,
    onBack: () -> Unit,
    onSettingsChange: ((AdhkarSettings) -> AdhkarSettings) -> Unit,
    passageActions: PassageActions,
    modifier: Modifier = Modifier,
) {
    var showsTextSize by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        topBar = {
            ScreenTopBar(
                title = stringResource(state.collection.title),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showsTextSize = true }) {
                        Icon(
                            painter = painterResource(DesignR.drawable.designsystem_ic_text_fields),
                            contentDescription = stringResource(DesignR.string.designsystem_text_size),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state !is DuaCollectionUiState.Ready) return@Scaffold
        DuaList(state, onSettingsChange, passageActions, Modifier.padding(padding))
        if (showsTextSize) {
            TextSizeSheet(
                size = state.settings.textSize,
                onSizeChange = { size -> onSettingsChange { it.copy(textSize = size) } },
                onDismiss = { showsTextSize = false },
            )
        }
    }
}

@Composable
private fun DuaList(
    state: DuaCollectionUiState.Ready,
    onSettingsChange: ((AdhkarSettings) -> AdhkarSettings) -> Unit,
    passageActions: PassageActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(dimensionResource(R.dimen.adhkar_card_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_card_padding)),
        modifier = modifier.fillMaxSize(),
    ) {
        itemsIndexed(state.duas, key = { index, _ -> index }) { index, dua ->
            Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_text_gap))) {
                if (index > 0) HorizontalDivider()
                if (index == 0 && !isArabicUi()) {
                    MeaningChips(state.settings, onSettingsChange, hasTransliteration = dua is DuaUi.FromBook)
                }
                val heading = heading(dua)
                val headingAbove = state.duas.getOrNull(index - 1)?.let { heading(it) }
                if (heading != null && heading != headingAbove) DuaHeading(heading)
                when (dua) {
                    is DuaUi.FromBook -> DhikrText(dua.dhikr, state.settings)
                    is DuaUi.FromQuran -> QuranDuaText(dua.passage, state, passageActions)
                }
            }
        }
    }
}

@Composable
private fun heading(dua: DuaUi): String? = when (dua) {
    is DuaUi.FromBook -> dua.chapter.inUiLanguage()
    is DuaUi.FromQuran -> dua.owner?.let { stringResource(it.title) }
}

@Composable
private fun DuaHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
    )
}

@Composable
private fun QuranDuaText(passage: Passage, state: DuaCollectionUiState.Ready, passageActions: PassageActions) {
    val wording = passageWording()
    Text(
        text = wording.reference(passage),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    PassageView(passage, state.settings.textSize, state.recited, passageActions)
    wording.meaning(passage)?.takeIf { state.settings.translation && !isArabicUi() }?.let {
        TranslationText(it, state.settings.textSize)
    }
}
