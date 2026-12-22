package com.tawakkul.core.testing

import com.tawakkul.core.data.RecentSearchRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeRecentSearchRepository(searches: List<String> = emptyList()) : RecentSearchRepository {
    override val searches = MutableStateFlow(searches)

    override suspend fun add(query: String) = searches.update { listOf(query) + (it - query) }

    override suspend fun remove(query: String) = searches.update { it - query }

    override suspend fun clear() {
        searches.value = emptyList()
    }
}
