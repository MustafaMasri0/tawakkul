package com.tawakkul.feature.adhkar

import com.tawakkul.core.model.AdhkarSettings

internal interface ReadingUi {
    val dhikr: List<DhikrUi>
    val settings: AdhkarSettings
    val place: Int
    val isFinished: Boolean
    val isMarkedDone: Boolean
    val missed: List<Int>
    val hasEnd: Boolean

    fun after(index: Int): Int
}
