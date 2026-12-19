package com.tawakkul.core.designsystem.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

enum class ReadingMode { Light, Dark, Sepia, Night }

enum class ContrastLevel { Standard, Medium, High }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TawakkulTheme(
    readingMode: ReadingMode = if (isSystemInDarkTheme()) ReadingMode.Dark else ReadingMode.Light,
    contrastLevel: ContrastLevel = systemContrastLevel(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dark = readingMode == ReadingMode.Dark || readingMode == ReadingMode.Night
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            else -> {
                colorSchemeFor(readingMode, contrastLevel)
            }
        }
    val pageColors =
        when (readingMode) {
            ReadingMode.Light -> LightPageColors
            ReadingMode.Sepia -> SepiaPageColors
            ReadingMode.Dark, ReadingMode.Night -> NightPageColors
        }
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    CompositionLocalProvider(LocalPageColors provides pageColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = if (arabic) ArabicTypography else LatinTypography,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

private fun colorSchemeFor(readingMode: ReadingMode, contrastLevel: ContrastLevel): ColorScheme = when (readingMode) {
    ReadingMode.Sepia -> {
        SepiaScheme
    }

    ReadingMode.Night -> {
        NightScheme
    }

    ReadingMode.Light -> {
        when (contrastLevel) {
            ContrastLevel.Standard -> LightScheme
            ContrastLevel.Medium -> LightMediumContrastScheme
            ContrastLevel.High -> LightHighContrastScheme
        }
    }

    ReadingMode.Dark -> {
        when (contrastLevel) {
            ContrastLevel.Standard -> DarkScheme
            ContrastLevel.Medium -> DarkMediumContrastScheme
            ContrastLevel.High -> DarkHighContrastScheme
        }
    }
}

@Composable
private fun systemContrastLevel(): ContrastLevel {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return ContrastLevel.Standard
    val uiModeManager = LocalContext.current.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager
    val contrast = uiModeManager.contrast
    return when {
        contrast >= HIGH_CONTRAST_THRESHOLD -> ContrastLevel.High
        contrast >= MEDIUM_CONTRAST_THRESHOLD -> ContrastLevel.Medium
        else -> ContrastLevel.Standard
    }
}

private const val MEDIUM_CONTRAST_THRESHOLD = 0.5f
private const val HIGH_CONTRAST_THRESHOLD = 1f
