package com.tawakkul.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val ArabicDigits: Locale = Locale.forLanguageTag("ar-u-nu-arab")

val Locale.isArabic: Boolean get() = language == ArabicDigits.language

fun formatNumber(value: Int, locale: Locale): String {
    val format = NumberFormat.getIntegerInstance(locale.withArabicDigits())
    format.isGroupingUsed = false
    return format.format(value)
}

fun formatDecimal(value: Float, locale: Locale): String =
    NumberFormat.getNumberInstance(locale.withArabicDigits()).format(value)

private fun Locale.withArabicDigits() = if (isArabic) ArabicDigits else this

fun formatArabicNumber(value: Int): String = formatNumber(value, ArabicDigits)

@Composable
@ReadOnlyComposable
fun isArabicUi(): Boolean = LocalConfiguration.current.locales[0].isArabic

@Composable
@ReadOnlyComposable
fun localizedNumber(value: Int): String = formatNumber(value, LocalConfiguration.current.locales[0])

@Composable
@ReadOnlyComposable
fun signedNumber(value: Int): String {
    val sign = if (value > 0) {
        "+"
    } else if (value < 0) {
        "\u2212"
    } else {
        ""
    }
    return sign + localizedNumber(abs(value))
}

@Composable
@ReadOnlyComposable
fun localizedDecimal(value: Float): String = formatDecimal(value, LocalConfiguration.current.locales[0])

@Composable
@ReadOnlyComposable
fun localizedDigits(text: String): String = formatDigits(text, LocalConfiguration.current.locales[0])

fun formatDigits(text: String, locale: Locale): String = if (locale.isArabic) {
    text.replace(Regex("[0-9]")) { formatArabicNumber(it.value.toInt()) }
} else {
    text
}
