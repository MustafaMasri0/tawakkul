package com.tawakkul.core.quran

import androidx.compose.runtime.Immutable
import com.tawakkul.core.model.VerseKey

@Immutable
data class PageInteraction(
    val selecting: Boolean,
    val onTap: () -> Unit,
    val onSelectVerse: (VerseKey) -> Unit,
    val onTapWord: ((verse: VerseKey, word: Int) -> Unit)? = null,
    val verseActions: List<VerseAccessibilityAction> = emptyList(),
)

@Immutable
data class VerseAccessibilityAction(val label: (VerseKey) -> String, val onAction: (VerseKey) -> Unit)
