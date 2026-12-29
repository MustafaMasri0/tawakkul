package com.tawakkul.feature.adhkar

import com.tawakkul.core.model.VerseRange

internal class PassageActions(val onPlay: (VerseRange) -> Unit = {}, val onOpen: (VerseRange) -> Unit = {})
