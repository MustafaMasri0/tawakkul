package com.tawakkul.core.testing

import com.tawakkul.core.data.FavoriteDhikrRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeFavoriteDhikrRepository(vararg dhikr: Int) : FavoriteDhikrRepository {
    override val favorites = MutableStateFlow(dhikr.toList())

    override suspend fun add(dhikr: Int) = favorites.update { if (dhikr in it) it else listOf(dhikr) + it }

    override suspend fun remove(dhikr: Int) = favorites.update { it - dhikr }
}
