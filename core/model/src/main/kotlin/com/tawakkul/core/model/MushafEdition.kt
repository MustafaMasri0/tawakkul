package com.tawakkul.core.model

enum class MushafEdition(val id: Int, val pageCount: Int) {
    MadaniV1(id = 1, pageCount = 604),
    ;

    val pages: IntRange get() = 1..pageCount

    companion object {
        fun fromId(id: Int): MushafEdition = entries.first { it.id == id }
    }
}
