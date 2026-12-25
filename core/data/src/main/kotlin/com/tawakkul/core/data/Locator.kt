package com.tawakkul.core.data

import com.tawakkul.core.prayertimes.Coordinates

fun interface Locator {
    suspend fun locate(): Coordinates?
}
