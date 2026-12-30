package com.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.DuaCollection
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.VerseKey
import kotlinx.serialization.Serializable

interface PanelRoute : NavKey

@Serializable
data class ReaderRoute(
    val verse: VerseKey? = null,
    val highlight: Boolean = false,
    val jump: String = "",
    val move: String = "",
) : NavKey

@Serializable
data class ContentsRoute(val shown: VerseKey, val readingPosition: VerseKey) : PanelRoute

@Serializable
data class SearchRoute(val opening: String = "", val asked: String = "") : PanelRoute

@Serializable
data object PlayerRoute : PanelRoute

@Serializable
data object RecitersRoute : PanelRoute

@Serializable
data object DownloadsRoute : PanelRoute

@Serializable
data class SurahDownloadsRoute(val recitation: String) : PanelRoute

@Serializable
data object HubRoute : PanelRoute

@Serializable
data class PrayerRoute(val prayer: Prayer) : PanelRoute

@Serializable
data class AdhanVoiceRoute(val prayer: Prayer) : PanelRoute

@Serializable
data object CityRoute : PanelRoute

@Serializable
data object CalculationRoute : PanelRoute

@Serializable
data class CalculationChoiceRoute(val choice: CalculationChoice) : PanelRoute

@Serializable
enum class CalculationChoice { Method, Asr, FarNorth }

@Serializable
data object IqamaRoute : PanelRoute

@Serializable
data object SilentModeRoute : PanelRoute

@Serializable
data object AlertHealthRoute : PanelRoute

@Serializable
data object QiblaRoute : PanelRoute

@Serializable
data object AdhkarRoute : PanelRoute

@Serializable
data class AdhkarSetRoute(val set: AdhkarSet) : PanelRoute

@Serializable
data object AdhkarSettingsRoute : PanelRoute

@Serializable
data object DuaCollectionsRoute : PanelRoute

@Serializable
data class DuaCollectionRoute(val collection: DuaCollection) : PanelRoute

@Serializable
data class OccasionsRoute(val searching: Boolean = false) : PanelRoute

@Serializable
data class ChapterRoute(val chapter: Int, val dhikr: Int? = null) : PanelRoute

@Serializable
data object FavoriteDhikrRoute : PanelRoute

@Serializable
data object OwnDhikrListRoute : PanelRoute

@Serializable
data class OwnDhikrRoute(val id: Int) : PanelRoute

@Serializable
data class OwnDhikrFormRoute(val id: Int? = null) : PanelRoute

@Serializable
data object NamesRoute : PanelRoute

@Serializable
data object CalendarRoute : PanelRoute

@Serializable
data object SettingsRoute : PanelRoute

@Serializable
data object OnboardingRoute : NavKey
