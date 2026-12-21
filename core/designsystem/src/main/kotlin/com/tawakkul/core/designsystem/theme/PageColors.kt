package com.tawakkul.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class PageColors(
    val paper: Color,
    val ink: Color,
    val frame: Color,
    val verseFocus: Color,
    val highlights: HighlightColors,
    val tajweed: TajweedColors,
)

@Immutable
data class HighlightColors(val sky: Color, val terracotta: Color, val sage: Color, val saffron: Color, val rose: Color)

@Immutable
data class TajweedColors(val red: Color, val green: Color, val blue: Color, val gray: Color, val orange: Color)

@Suppress("ComposeCompositionLocalUsage")
internal val LocalPageColors = staticCompositionLocalOf { LightPageColors }

object TawakkulTheme {
    val pageColors: PageColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPageColors.current

    fun pageColorsOf(mode: ReadingMode): PageColors = when (mode) {
        ReadingMode.Light -> LightPageColors
        ReadingMode.Sepia -> SepiaPageColors
        ReadingMode.Dark, ReadingMode.Night -> NightPageColors
    }
}
