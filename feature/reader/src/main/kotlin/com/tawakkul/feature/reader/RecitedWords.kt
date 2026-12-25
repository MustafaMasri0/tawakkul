package com.tawakkul.feature.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.WordRange
import kotlinx.coroutines.flow.flowOf

@Composable
internal fun recitedWords(state: ReaderUiState.Ready, shows: (Verse) -> Boolean): () -> WordRange? {
    val recitation = state.recitation?.takeIf { state.selection == null && shows(it.spot.verse) }
    val words by (recitation?.words ?: NoWords).collectAsStateWithLifecycle(initialValue = null)
    return { words }
}

private val NoWords = flowOf<WordRange?>(null)
