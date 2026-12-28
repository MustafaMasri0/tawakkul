package com.tawakkul.feature.prayer

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.alarms.health.HealthReport
import com.tawakkul.core.alarms.health.PhoneMaker
import com.tawakkul.core.alarms.health.PhoneState
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.ExpectedAlert
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.navigation.CalculationChoice
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerSettings
import com.tawakkul.core.testing.Cities
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1250dp-xhdpi", sdk = [35])
class PrayerSettingsScreenshotTest(private val language: String, private val mode: ReadingMode) {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun useThe24HourClock() = ShadowSettings.set24HourTimeFormat(true)

    @Test
    fun calculation() = capture("calculation") {
        CalculationScreen(ready(PrayerSettings().moveAdhan(Prayer.Fajr, -2).moveHijri(1)), CalculationActions())
    }

    @Test
    fun noCity() = capture("no_city") { CalculationScreen(CalculationUiState.NoCity, CalculationActions()) }

    @Test
    @Config(qualifiers = "w390dp-h1500dp-xhdpi")
    fun methods() = capture("methods") {
        CalculationChoiceScreen(CalculationChoice.Method, ready(PrayerSettings()), ChoiceActions())
    }

    @Test
    fun farNorth() = capture("far_north") {
        CalculationChoiceScreen(CalculationChoice.FarNorth, ready(PrayerSettings()), ChoiceActions())
    }

    @Test
    fun publishedIqama() = capture("iqama_published") {
        IqamaScreen(iqama(Cities.Riyadh, SaudiMinutes), IqamaActions())
    }

    @Test
    fun mosqueIqama() = capture("iqama_mosque") {
        val mosque = iqama(Cities.Amman, emptyMap(), mapOf(Prayer.Maghrib to 5, Prayer.Isha to 15))
        IqamaScreen(mosque.copy(mosqueKhutbah = LocalTime.of(12, 10)), IqamaActions())
    }

    @Test
    @Config(qualifiers = "w360dp-h2000dp-xhdpi")
    fun largeText() {
        RuntimeEnvironment.setFontScale(1.8f)
        capture("large_text") { CalculationScreen(ready(PrayerSettings()), CalculationActions()) }
    }

    @Test
    fun healthyAlerts() = capture("health_fine") {
        AlertHealthScreen(
            HealthReport(on = Prayer.entries.toSet(), isAudible = true, city = Cities.Riyadh),
            AlertHealthActions(),
        )
    }

    @Test
    @Config(qualifiers = "w390dp-h1500dp-xhdpi")
    fun blockedAlerts() = capture("health_blocked") { AlertHealthScreen(blocked, AlertHealthActions()) }

    @Test
    @Config(qualifiers = "w360dp-h2800dp-xhdpi")
    fun blockedAlertsInLargeText() {
        RuntimeEnvironment.setFontScale(1.8f)
        capture("health_large_text") { AlertHealthScreen(blocked, AlertHealthActions()) }
    }

    @Test
    fun silentMode() = capture("silent_mode") {
        SilentModeScreen(SilentModeUiState.Ready(isOn = true, minutes = 20, isAllowed = true), SilentModeActions())
    }

    @Test
    fun silentModeNotAllowed() = capture("silent_mode_not_allowed") {
        SilentModeScreen(
            SilentModeUiState.Ready(isOn = true, minutes = 10, isAllowed = false, mayBeLate = true),
            SilentModeActions(),
        )
    }

    @Test
    fun khutbahTime() {
        show { KhutbahDialog(LocalTime.of(12, 30), onDismiss = {}, onConfirm = {}) }
        compose.onNode(isDialog()).captureRoboImage(path("khutbah_time"))
    }

    private fun ready(settings: PrayerSettings): CalculationUiState.Ready {
        val city = Cities.Amman
        return CalculationUiState.Ready(
            place = Place(city, city.coordinates, chosenByHand = true),
            settings = settings,
            calculation = settings.calculationIn(city.country),
            usual = Calculation.forCountry(city.country),
            adhan = adhan,
            hijriDate = LocalDate.parse("2026-12-26").plusDays(settings.hijriDays.toLong()),
        )
    }

    private fun iqama(city: City, published: Map<Prayer, Int>, mosque: Map<Prayer, Int> = emptyMap()) =
        IqamaUiState.Ready(
            country = city.country,
            prayers = adhan.mapValues { (prayer, time) -> PrayerIqama(time, published[prayer], mosque[prayer]) },
            publishedKhutbah = null,
            mosqueKhutbah = null,
        )

    private fun capture(name: String, content: @Composable () -> Unit) {
        show(content)
        compose.onNode(isRoot()).captureRoboImage(path(name))
    }

    private fun path(name: String) =
        "build/outputs/roborazzi/prayer_settings_${name}_${mode.name.lowercase()}_$language.png"

    private fun show(content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers(if (language == "ar") "+ar-ldrtl" else "+en")
        ApplicationProvider.getApplicationContext<Application>().applicationInfo.run {
            flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
        val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TawakkulTheme(readingMode = mode, content = content)
            }
        }
    }

    companion object {
        private val blocked = HealthReport(
            on = Prayer.entries.toSet(),
            isAudible = true,
            city = Cities.Riyadh,
            problems = AlertProblem.entries - AlertProblem.SomeNotifications,
            missed = ExpectedAlert("Adhan", Prayer.Asr, Instant.EPOCH),
            waitsForTheVoice = true,
            isQuietNow = true,
            phone = PhoneState(maker = PhoneMaker.Samsung, pausesUnusedApps = true),
        )
        private val SaudiMinutes = Prayer.entries.zip(listOf(25, 20, 20, 10, 20)).toMap()
        private val adhan = Prayer.entries.zip(
            listOf(
                LocalTime.of(5, 9),
                LocalTime.of(11, 37),
                LocalTime.of(14, 20),
                LocalTime.of(16, 39),
                LocalTime.of(18, 0),
            ),
        ).toMap()

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun looks(): List<Array<Any>> =
            listOf(arrayOf<Any>("en", ReadingMode.Light), arrayOf<Any>("ar", ReadingMode.Dark))
    }
}
