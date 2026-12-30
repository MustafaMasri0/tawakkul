package com.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey
import java.util.UUID

fun MutableList<NavKey>.open(
    route: NavKey,
    besidePanel: Boolean = false,
    newId: () -> String = { UUID.randomUUID().toString() },
) {
    when (route) {
        is ReaderRoute -> if (!besidePanel || !moveReader(route, newId)) jump(route, newId)
        is PanelRoute -> openPanel(route, newId)
        else -> if (lastOrNull() != route) add(route)
    }
}

fun MutableList<NavKey>.returnToReader() {
    while (isNotEmpty() && last() !is ReaderRoute) removeAt(lastIndex)
    if (isEmpty()) add(ReaderRoute())
}

fun MutableList<NavKey>.continueReading(newId: () -> String = { UUID.randomUUID().toString() }) {
    returnToReader()
    if ((last() as ReaderRoute).verse == null) return
    clear()
    add(ReaderRoute(jump = newId()))
}

private val List<NavKey>.panelStart: Int get() = size - takeLastWhile { it is PanelRoute }.size

private fun MutableList<NavKey>.moveReader(route: ReaderRoute, newId: () -> String): Boolean {
    val index = panelStart - 1
    val reader = getOrNull(index) as? ReaderRoute
    if (reader == null || index == lastIndex) return false
    this[index] = route.copy(jump = reader.jump, move = newId())
    return true
}

private fun MutableList<NavKey>.jump(route: ReaderRoute, newId: () -> String) {
    val current = lastOrNull()
    val wayBack = wayBack()
    clear()
    val continuesReading = current is ContentsRoute && current.readingPosition == route.verse
    if (!continuesReading) add(ReaderRoute(jump = newId()))
    addAll(wayBack)
    add(route.copy(jump = newId()))
}

private fun List<NavKey>.wayBack(): List<NavKey> = when (lastOrNull()) {
    is SearchRoute -> takeLast(1)
    is AdhkarSetRoute, is ChapterRoute, is DuaCollectionRoute -> drop(panelStart)
    else -> emptyList()
}

private val PanelRoute.opensFromPlayer: Boolean get() = this is RecitersRoute || this is SurahDownloadsRoute

private fun MutableList<NavKey>.openPanel(route: PanelRoute, newId: () -> String) {
    val index = (panelStart..lastIndex).firstOrNull { this[it]::class == route::class }
    if (index != null && last() == PlayerRoute && route.opensFromPlayer) {
        removeAt(index)
        add(route)
        return
    }
    if (index == null) {
        add(if (route is SearchRoute) SearchRoute(opening = newId()) else route)
        return
    }
    val opened = this[index]
    subList(index + 1, size).clear()
    this[index] = if (opened is SearchRoute) opened.copy(asked = newId()) else route
}
