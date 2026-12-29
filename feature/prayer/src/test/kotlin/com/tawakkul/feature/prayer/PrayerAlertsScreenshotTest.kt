package com.tawakkul.feature.prayer

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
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
@Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [35])
class PrayerAlertsScreenshotTest(private val language: String, private val mode: ReadingMode) {
    private val maghrib = AlertTimes(false, LocalTime.of(17, 12), LocalTime.of(17, 22), khutbah = null, hasIqama = true)

    @Before
    fun useThe24HourClock() = ShadowSettings.set24HourTimeFormat(true)

    @Test
    fun adhan() = alerts(
        "adhan",
        PrayerAlertsUiState.Ready(
            prayer = Prayer.Maghrib,
            times = maghrib,
            alerts = PrayerAlerts(PrayerSound.Adhan, reminderMinutes = 15, iqamaReminder = true),
            remindsOfAdhkar = true,
        ),
    )

    @Test
    fun off() = alerts("off", PrayerAlertsUiState.Ready(Prayer.Fajr, maghrib, PrayerAlerts()))

    @Test
    fun late() = alerts(
        "late",
        PrayerAlertsUiState.Ready(Prayer.Fajr, maghrib, PrayerAlerts(PrayerSound.Short), mayBeLate = true),
    )

    @Test
    @Config(qualifiers = "w360dp-h1300dp-xhdpi")
    fun largeTextOnASmallPhone() {
        RuntimeEnvironment.setFontScale(1.8f)
        alerts(
            "large_text",
            PrayerAlertsUiState.Ready(
                Prayer.Maghrib,
                maghrib,
                PrayerAlerts(PrayerSound.Silent, reminderMinutes = 15),
            ),
        )
    }

    @Test
    fun voices() = capture("voices") {
        AdhanVoiceScreen(
            state = AdhanVoiceUiState.Ready(
                prayer = Prayer.Maghrib,
                voices = listOf(
                    VoiceRow(Muezzin.Alafasy, 1_995_676, isSaved = true, sample = SampleState(isPlaying = true)),
                    VoiceRow(Muezzin.AliMulla, 18_103_748, isChosen = true),
                ),
                volume = 0.8f,
            ),
            onBack = {},
            onChoose = {},
            onToggleSample = {},
            onVolumeChange = {},
        )
    }

    @Test
    fun troubledVoices() = capture("troubled_voices") {
        AdhanVoiceScreen(
            state = AdhanVoiceUiState.Ready(
                prayer = Prayer.Maghrib,
                voices = listOf(
                    VoiceRow(
                        Muezzin.Alafasy,
                        1_995_676,
                        isChosen = true,
                        downloadFailed = true,
                        sample = SampleState(hasFailed = true),
                    ),
                    VoiceRow(Muezzin.AliMulla, 18_103_748),
                ),
                volume = 0.8f,
            ),
            onBack = {},
            onChoose = {},
            onToggleSample = {},
            onVolumeChange = {},
        )
    }

    private fun alerts(name: String, state: PrayerAlertsUiState) =
        capture(name) { PrayerAlertsScreen(state, PrayerAlertsActions()) }

    private fun capture(name: String, content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers(if (language == "ar") "+ar-ldrtl" else "+en")
        ApplicationProvider.getApplicationContext<Application>().applicationInfo.run {
            flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
        val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        captureRoboImage("build/outputs/roborazzi/alerts_${name}_${mode.name.lowercase()}_$language.png") {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TawakkulTheme(readingMode = mode, content = content)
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
