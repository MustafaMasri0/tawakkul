package com.tawakkul.core.model

data class Surah(
    val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val meaning: String,
    val verseCount: Int,
    val revelation: Revelation,
    val firstPage: Int,
)

enum class Revelation { Meccan, Medinan }
