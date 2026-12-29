package com.tawakkul.core.designsystem.theme

import androidx.compose.material3.Typography

internal val LatinTypography = Typography(
    displayLarge = rubik(57, 64, 400),
    displayMedium = rubik(45, 52, 400),
    displaySmall = rubik(36, 44, 400),
    headlineLarge = rubik(32, 40, 400),
    headlineMedium = rubik(28, 36, 400),
    headlineSmall = rubik(24, 32, 400),
    titleLarge = rubik(22, 28, 400),
    titleMedium = rubik(16, 24, 500),
    titleSmall = rubik(14, 20, 500),
    bodyLarge = rubik(16, 24, 400),
    bodyMedium = rubik(14, 20, 400),
    bodySmall = rubik(12, 16, 400),
    labelLarge = rubik(14, 20, 500),
    labelMedium = rubik(12, 16, 500),
    labelSmall = rubik(11, 16, 500),
)

internal val ArabicTypography = Typography(
    displayLarge = rubik(57, 80, 600),
    displayMedium = rubik(45, 64, 600),
    displaySmall = rubik(36, 52, 600),
    headlineLarge = rubik(32, 48, 500),
    headlineMedium = rubik(28, 42, 500),
    headlineSmall = rubik(24, 36, 500),
    titleLarge = rubik(22, 34, 500),
    titleMedium = rubik(16, 26, 500),
    titleSmall = rubik(14, 22, 500),
    bodyLarge = rubik(16, 28, 400),
    bodyMedium = rubik(14, 24, 400),
    bodySmall = rubik(13, 20, 400),
    labelLarge = rubik(14, 22, 500),
    labelMedium = rubik(13, 20, 500),
    labelSmall = rubik(12, 18, 500),
)

object ReadingTypography {
    val adhkarArabic = amiri(24, 48, 400)
    val longArabic = amiri(19, 36, 400)
    val translation = rubik(17, 28, 400)
    val transliteration = rubik(15, 24, 400)
}
