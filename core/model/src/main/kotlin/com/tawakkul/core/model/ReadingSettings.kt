package com.tawakkul.core.model

enum class PageColour { Automatic, Light, Sepia, Night }

data class ReadingSettings(
    val pageColour: PageColour = PageColour.Automatic,
    val keepScreenOn: Boolean = true,
    val volumeKeysTurnPages: Boolean = false,
)
