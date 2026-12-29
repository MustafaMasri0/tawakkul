package com.tawakkul.core.model

data class AdhkarSettings(
    val textSize: Int = AdhkarTextSize.DEFAULT,
    val translation: Boolean = true,
    val transliteration: Boolean = false,
    val plainReading: Boolean = false,
)

object AdhkarTextSize {
    const val DEFAULT = 24

    val sizes = TextSizes(min = 20, max = 36, step = 4)
}
