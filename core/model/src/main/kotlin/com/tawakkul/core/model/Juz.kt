package com.tawakkul.core.model

data class Juz(val number: Int, val start: VerseKey, val page: Int, val quarters: List<HizbQuarter>)

data class HizbQuarter(val number: Int, val start: VerseKey, val page: Int) {
    val hizb: Int get() = (number - 1) / QUARTERS_PER_HIZB + 1
    val quarter: Int get() = (number - 1) % QUARTERS_PER_HIZB

    companion object {
        const val QUARTERS_PER_HIZB = 4
        const val PER_JUZ = 8
    }
}
