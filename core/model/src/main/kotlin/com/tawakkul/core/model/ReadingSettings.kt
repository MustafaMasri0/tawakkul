package com.tawakkul.core.model

enum class ReadingView { Mushaf, Flowing, VerseByVerse }

enum class PageColour { Automatic, Light, Sepia, Night }

enum class LineSpacing { Compact, Normal, Relaxed }

data class ReadingSettings(
    val view: ReadingView = ReadingView.Mushaf,
    val pageColour: PageColour = PageColour.Automatic,
    val textSize: Int = TextSize.DEFAULT,
    val lineSpacing: LineSpacing = LineSpacing.Normal,
    val pageNumbers: Boolean = true,
    val keepScreenOn: Boolean = true,
    val volumeKeysTurnPages: Boolean = false,
)
