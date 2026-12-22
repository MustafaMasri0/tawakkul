package com.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey
import java.util.UUID

fun MutableList<NavKey>.open(route: NavKey, newId: () -> String = { UUID.randomUUID().toString() }) {
    val current = lastOrNull()
    when (route) {
        is ReaderRoute -> {
            clear()
            if (current is SearchRoute) {
                add(ReaderRoute(jump = newId()))
                add(current)
            }
            add(route.copy(jump = newId()))
        }

        is SearchRoute -> if (current !is SearchRoute) add(SearchRoute(opening = newId()))

        else -> if (current != route) add(route)
    }
}
