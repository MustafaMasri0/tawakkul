package com.tawakkul.core.quran

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
internal data class WordColors(val fill: Color, val ink: Color)

@Composable
internal fun wordColors() = with(MaterialTheme.colorScheme) { WordColors(fill = primary, ink = onPrimary) }
