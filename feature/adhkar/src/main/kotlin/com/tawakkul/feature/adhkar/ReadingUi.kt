package com.tawakkul.feature.adhkar

import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings

internal interface ReadingUi {
    val dhikr: List<DhikrUi>
    val settings: AdhkarSettings
    val place: Int
    val isFinished: Boolean
    val isMarkedDone: Boolean
    val missed: List<Int>
    val hasEnd: Boolean
    val recited: RecitedVerses?
    val offersAlMulk: Boolean
    val next: AdhkarSet? get() = null
    val asks: Asks get() = Asks()
    val endsWithMore: Boolean get() = next != null || asks.toRemind

    fun after(index: Int): Int
}
