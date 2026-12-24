package com.tawakkul.core.model

enum class VersePause(val seconds: Int? = null) {
    None,
    TwoSeconds(seconds = 2),
    FiveSeconds(seconds = 5),
    TenSeconds(seconds = 10),
    VerseLength,
}
