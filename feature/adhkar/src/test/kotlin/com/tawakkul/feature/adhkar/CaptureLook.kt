package com.tawakkul.feature.adhkar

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
import org.robolectric.RuntimeEnvironment

@OptIn(ExperimentalRoborazziApi::class)
internal fun captureLook(name: String, language: String, mode: ReadingMode, content: @Composable () -> Unit) {
    RuntimeEnvironment.setQualifiers(if (language == "ar") "+ar-ldrtl" else "+en")
    ApplicationProvider.getApplicationContext<Application>().applicationInfo.run {
        flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL
    }
    val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    captureRoboImage("build/outputs/roborazzi/adhkar_${name}_${mode.name.lowercase()}_$language.png") {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            TawakkulTheme(readingMode = mode) { content() }
        }
    }
}
