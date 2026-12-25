package com.tawakkul.feature.hub

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.data.LocationSearch
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.testing.Cities
import java.time.LocalTime
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1100dp-xhdpi", sdk = [35])
class HubScreenshotTest(private val language: String, private val mode: ReadingMode) {
    @Before
    fun useThe24HourClock() = ShadowSettings.set24HourTimeFormat(true)

    @Test
    fun noCity() = capture("no_city", PrayerTimes.NoPlace)

    @Test
    fun locationNotFound() = capture("location_not_found", PrayerTimes.NoPlace, LocationSearch.NotFound)

    @Test
    fun afterAsrInRiyadh() = capture("riyadh", HubFixtures.times(Cities.Riyadh, "2026-12-23T16:05", iqama = true))

    @Test
    fun afterIshaInAmman() = capture("amman_night", HubFixtures.times(Cities.Amman, "2026-12-23T21:10"))

    @Test
    fun fridayInDubai() =
        capture("dubai_friday", HubFixtures.times(Cities.Dubai, "2026-12-25T11:50", khutbah = LocalTime.of(12, 45)))

    @Test
    fun fridayInRiyadhOnThe12HourClock() {
        ShadowSettings.set24HourTimeFormat(false)
        capture("riyadh_friday", HubFixtures.times(Cities.Riyadh, "2026-12-25T11:50", iqama = true))
    }

    @Test
    @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun largestTextOnThe12HourClock() {
        ShadowSettings.set24HourTimeFormat(false)
        RuntimeEnvironment.setFontScale(2f)
        capture("largest_text", HubFixtures.times(Cities.Riyadh, "2026-12-26T01:10", iqama = true))
    }

    @Test
    @Config(qualifiers = "w360dp-h1300dp-xhdpi")
    fun largeTextOnASmallPhone() {
        RuntimeEnvironment.setFontScale(1.8f)
        capture("large_text", HubFixtures.times(Cities.Riyadh, "2026-12-25T09:05", iqama = true))
    }

    @Test
    fun askingAboutTheAdhan() = capture(
        "adhan_question",
        HubFixtures.times(Cities.Riyadh, "2026-12-23T16:05", iqama = true),
        alerts = AlertsState(asksAboutTheAdhan = true),
    )

    @Test
    fun notificationsBlocked() = capture(
        "blocked",
        HubFixtures.times(Cities.Riyadh, "2026-12-23T16:05", iqama = true),
        alerts = AlertsState(problem = AlertProblem.Notifications),
    )

    @Test
    fun phoneInAnotherTimeZone() = capture(
        "clock",
        HubFixtures.times(Cities.Amman, "2026-12-23T16:05"),
        alerts = AlertsState(on = Prayer.entries.toSet(), problem = AlertProblem.Clock),
    )

    private fun capture(
        name: String,
        times: PrayerTimes,
        location: LocationSearch = LocationSearch.Idle,
        alerts: AlertsState = AlertsState(on = setOf(Prayer.Fajr, Prayer.Maghrib)),
    ) {
        RuntimeEnvironment.setQualifiers(if (language == "ar") "+ar-ldrtl" else "+en")
        ApplicationProvider.getApplicationContext<Application>().applicationInfo.run {
            flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
        val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        captureRoboImage("build/outputs/roborazzi/hub_${name}_${mode.name.lowercase()}_$language.png") {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TawakkulTheme(readingMode = mode) {
                    HubScreen(HubUiState.Ready(times, HubFixtures.reading, location, alerts), HubActions())
                }
            }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun looks(): List<Array<Any>> =
            listOf(arrayOf<Any>("en", ReadingMode.Light), arrayOf<Any>("ar", ReadingMode.Dark))
    }
}
