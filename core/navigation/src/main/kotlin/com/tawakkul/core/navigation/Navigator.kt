package com.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey

fun interface Navigator {
    fun navigate(route: NavKey)
}
