package com.tawakkul.feature.prayer

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.data.CompassAccuracy
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.testing.Cities
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [35])
class QiblaScreenshotTest(private val language: String, private val mode: ReadingMode) {
    @Test
    fun turning() = capture("turning", QiblaGuide.Compass(149, 12, CompassAccuracy.Good))

    @Test
    fun facing() = capture("facing", QiblaGuide.Compass(161, 0, CompassAccuracy.Good))

    @Test
    fun lowAccuracy() = capture("low_accuracy", QiblaGuide.Compass(300, -139, CompassAccuracy.Low))

    @Test
    fun noCompass() = capture("no_compass", QiblaGuide.NoCompass)

    @Test
    fun nearTheKaaba() = capture("near_the_kaaba", QiblaGuide.NearTheKaaba)

    @Test
    @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun largeText() {
        RuntimeEnvironment.setFontScale(1.8f)
        capture("large_text", QiblaGuide.Compass(149, 12, CompassAccuracy.Fair))
    }

    private fun capture(name: String, guide: QiblaGuide) {
        RuntimeEnvironment.setQualifiers(if (language == "ar") "+ar-ldrtl" else "+en")
        ApplicationProvider.getApplicationContext<Application>().applicationInfo.run {
            flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
        val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        captureRoboImage("build/outputs/roborazzi/qibla_${name}_${mode.name.lowercase()}_$language.png") {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TawakkulTheme(readingMode = mode) {
                    QiblaScreen(QiblaUiState.Ready(Cities.Amman, 161, 1234, guide), onBack = {})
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
