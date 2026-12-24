package com.tawakkul.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.R
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
@ReadOnlyComposable
fun localizedSize(bytes: Long): String {
    val megabytes = BigDecimal(bytes).movePointLeft(MEGABYTE_DIGITS)
    val gigabytes = megabytes >= BigDecimal(MEGABYTES_IN_GIGABYTE)
    val amount = if (gigabytes) megabytes.movePointLeft(GIGABYTE_DIGITS) else megabytes
    val decimals = if (gigabytes || amount < BigDecimal.TEN) 1 else 0
    val rounded = amount.setScale(decimals, RoundingMode.HALF_UP).toPlainString()
    val shown = if (isArabicUi()) localizedDigits(rounded).replace('.', ARABIC_DECIMAL_SEPARATOR) else rounded
    return stringResource(
        if (gigabytes) R.string.designsystem_gigabytes else R.string.designsystem_megabytes,
        shown,
    )
}

private const val MEGABYTE_DIGITS = 6
private const val GIGABYTE_DIGITS = 3
private const val MEGABYTES_IN_GIGABYTE = 1_000
private const val ARABIC_DECIMAL_SEPARATOR = '٫'
