package com.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.model.VerseKey
import kotlinx.serialization.Serializable

@Serializable
data class ReaderRoute(val verse: VerseKey? = null, val highlight: Boolean = false, val jump: String = "") : NavKey

@Serializable
data class ContentsRoute(val shown: VerseKey, val readingPosition: VerseKey) : NavKey

@Serializable
data class SearchRoute(val opening: String = "") : NavKey

@Serializable
data object HubRoute : NavKey

@Serializable
data object PrayerRoute : NavKey

@Serializable
data object QiblaRoute : NavKey

@Serializable
data object AdhkarRoute : NavKey

@Serializable
data object NamesRoute : NavKey

@Serializable
data object CalendarRoute : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data object OnboardingRoute : NavKey
