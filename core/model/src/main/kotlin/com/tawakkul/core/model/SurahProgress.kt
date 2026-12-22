package com.tawakkul.core.model

data class SurahProgress(val surah: Surah, val pagesLeft: Int, val fraction: Float)

fun Surah.progressAt(page: Int, lastPage: Int) = SurahProgress(
    surah = this,
    pagesLeft = lastPage - page,
    fraction = (page - firstPage + 1).toFloat() / (lastPage - firstPage + 1),
)
