package com.tawakkul.core.model

@JvmInline
value class HizbQuarter(val number: Int) {
    init {
        require(number in QUARTERS) { "hizb quarter $number is outside $QUARTERS" }
    }

    val hizb: Int get() = (number - 1) / PER_HIZB + 1

    val juz: Int get() = (number - 1) / PER_JUZ + 1

    val quarterOfHizb: Int get() = (number - 1) % PER_HIZB

    val startsJuz: Boolean get() = (number - 1) % PER_JUZ == 0

    private companion object {
        const val PER_HIZB = 4
        const val PER_JUZ = 8
        val QUARTERS = 1..240
    }
}
