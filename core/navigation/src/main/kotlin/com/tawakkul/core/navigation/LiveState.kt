package com.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Prayer
import java.time.Duration
import java.time.LocalTime

sealed interface LiveState {
    val destination: NavKey

    val canBeDismissed: Boolean get() = false

    data object SetPrayerTimes : LiveState {
        override val destination: NavKey = HubRoute
    }

    data class NextPrayer(val prayer: Prayer, val isJumuah: Boolean, val time: LocalTime, val countdown: Duration?) :
        LiveState {
        override val destination: NavKey = HubRoute
    }

    data class Adhkar(val set: AdhkarSet, val said: Int? = null, val size: Int = 0) : LiveState {
        override val destination: NavKey = AdhkarSetRoute(set)

        override val canBeDismissed = true
    }
}
