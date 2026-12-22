package com.tawakkul.feature.reader

import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp
import com.tawakkul.core.designsystem.layout.WindowLayout
import com.tawakkul.core.designsystem.layout.windowLayout

internal val readerSideInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBarsIgnoringVisibility
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal)

@Composable
internal fun usesLargeText(): Boolean = LocalDensity.current.fontScale >= LARGE_FONT_SCALE

@Composable
internal fun stacksReaderTitle(): Boolean =
    usesLargeText() && !(windowLayout() == WindowLayout.Compact && isLandscape())

@Composable
private fun isLandscape() = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

@Composable
internal fun readerTitleHeight(): Dp {
    val typography = MaterialTheme.typography
    val labelLines = if (stacksReaderTitle()) 2 else 1
    val text = with(LocalDensity.current) {
        typography.titleMedium.lineHeight.toDp() + typography.labelMedium.lineHeight.toDp() * labelLines
    }
    val progress = dimensionResource(R.dimen.reader_progress_gap) + dimensionResource(R.dimen.reader_progress_height)
    return (text + progress).coerceAtLeast(dimensionResource(R.dimen.reader_title_height))
}

@Composable
internal fun readerBarHeight(): Dp = readerTitleHeight() + dimensionResource(R.dimen.reader_bar_padding) * 2

private const val LARGE_FONT_SCALE = 1.3f
