package app.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey
import app.tawakkul.core.model.VerseKey
import kotlinx.serialization.Serializable

@Serializable
data class ReaderRoute(val verse: VerseKey? = null) : NavKey

@Serializable
data object ContentsRoute : NavKey

@Serializable
data object SearchRoute : NavKey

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
