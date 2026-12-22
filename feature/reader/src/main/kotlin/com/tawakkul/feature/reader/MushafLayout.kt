package com.tawakkul.feature.reader

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.dimensionResource
import com.tawakkul.core.designsystem.layout.WindowLayout
import com.tawakkul.core.designsystem.layout.windowLayout
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.ReadingView

internal enum class MushafLayout(val pagesPerView: Int = 1) {
    Page,
    Column,
    LargePage,
    Spread(pagesPerView = 2),
    ;

    val isLarge: Boolean get() = this == LargePage || this == Spread

    val viewCount: Int get() = MushafEdition.MadaniV1.pageCount / pagesPerView

    fun viewOf(page: Int): Int = (page - 1) / pagesPerView

    fun pagesIn(view: Int): IntRange = view * pagesPerView + 1..(view + 1) * pagesPerView

    fun pagesWith(page: Int): IntRange = pagesIn(viewOf(page))
}

internal fun ReaderUiState.Ready.pagesIn(layout: MushafLayout): IntRange =
    if (settings.view == ReadingView.Mushaf) layout.pagesWith(page) else page..page

@Composable
internal fun mushafLayout(panelOpen: Boolean): MushafLayout {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val fitsBoth = LocalWindowInfo.current.containerDpSize.width >=
        dimensionResource(R.dimen.reader_spread_beside_panel_width)
    return when (windowLayout()) {
        WindowLayout.Compact -> if (landscape) MushafLayout.Column else MushafLayout.Page
        WindowLayout.BottomSheet -> MushafLayout.LargePage
        WindowLayout.SidePanel -> if (panelOpen && !fitsBoth) MushafLayout.LargePage else MushafLayout.Spread
    }
}
