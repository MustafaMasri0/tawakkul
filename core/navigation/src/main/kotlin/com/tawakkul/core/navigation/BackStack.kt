package com.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey
import java.util.UUID

fun MutableList<NavKey>.open(route: NavKey, newJump: () -> String = { UUID.randomUUID().toString() }) {
    if (route is ReaderRoute) {
        clear()
        add(route.copy(jump = newJump()))
    } else if (lastOrNull() != route) {
        add(route)
    }
}
