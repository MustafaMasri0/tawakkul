package com.tawakkul.feature.reader

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.SurahProgress
import com.tawakkul.core.quran.surahName

@Composable
internal fun ReaderTopBar(
    progress: SurahProgress,
    place: ReaderPlace,
    onOpenContents: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = surahName(progress.surah)
    val pageText = numberRange(place.pages)
    val progressText = if (progress.pagesLeft == 0) {
        stringResource(R.string.reader_last_page)
    } else {
        pluralStringResource(R.plurals.reader_pages_left, progress.pagesLeft, localizedNumber(progress.pagesLeft))
    }
    val spread = place.pages.first != place.pages.last
    val openContents = if (spread) R.string.reader_open_contents_spread else R.string.reader_open_contents
    val titleDescription = stringResource(openContents, name, pageText, progressText)
    Surface(color = TawakkulTheme.pageColors.paper, modifier = modifier.fillMaxWidth()) {
        Column {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBarsIgnoringVisibility))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .windowInsetsPadding(readerSideInsets)
                    .height(readerBarHeight())
                    .padding(horizontal = dimensionResource(R.dimen.reader_bar_padding)),
            ) {
                Surface(
                    onClick = onOpenContents,
                    color = TawakkulTheme.pageColors.paper,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .weight(1f)
                        .height(readerTitleHeight())
                        .semantics(mergeDescendants = true) { contentDescription = titleDescription },
                ) {
                    SurahTitle(name, placeText(place), progressText, progress.fraction)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        painter = painterResource(DesignR.drawable.designsystem_ic_text_fields),
                        contentDescription = stringResource(R.string.reader_reading_settings),
                    )
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(
                        painter = painterResource(DesignR.drawable.designsystem_ic_search),
                        contentDescription = stringResource(R.string.reader_search),
                    )
                }
            }
        }
    }
}

internal data class ReaderPlace(val juz: IntRange, val pages: IntRange)

@Composable
private fun placeText(place: ReaderPlace): String {
    val text = when {
        place.pages.first == place.pages.last -> R.string.reader_juz_page
        place.juz.first == place.juz.last -> R.string.reader_juz_pages
        else -> R.string.reader_two_juz_pages
    }
    return stringResource(text, numberRange(place.juz), numberRange(place.pages))
}

@Composable
private fun numberRange(numbers: IntRange): String = if (numbers.first == numbers.last) {
    localizedNumber(numbers.first)
} else {
    stringResource(R.string.reader_number_range, localizedNumber(numbers.first), localizedNumber(numbers.last))
}

@Composable
internal fun SurahTitle(name: String, place: String, progressText: String, fraction: Float) {
    val stacked = stacksReaderTitle()
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .padding(horizontal = dimensionResource(R.dimen.reader_title_padding))
            .clearAndSetSemantics {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (!stacked) TitleLabel(place, Modifier.padding(start = dimensionResource(R.dimen.reader_title_gap)))
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_expand_more),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (stacked) TitleLabel(place)
        TitleLabel(progressText)
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .padding(top = dimensionResource(R.dimen.reader_progress_gap))
                .width(dimensionResource(R.dimen.reader_progress_width))
                .height(dimensionResource(R.dimen.reader_progress_height)),
        )
    }
}

@Composable
private fun TitleLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
internal fun ReaderWindowEffects(barsVisible: Boolean, darkPage: Boolean, keepScreenOn: Boolean) {
    val activity: Activity? = LocalActivity.current
    val view = LocalView.current
    DisposableEffect(activity, view, barsVisible, darkPage) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val lightStatusBars = controller?.isAppearanceLightStatusBars
        val lightNavigationBars = controller?.isAppearanceLightNavigationBars
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.isAppearanceLightStatusBars = !darkPage
        controller?.isAppearanceLightNavigationBars = !darkPage
        if (barsVisible) {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            lightStatusBars?.let { controller.isAppearanceLightStatusBars = it }
            lightNavigationBars?.let { controller.isAppearanceLightNavigationBars = it }
        }
    }
    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
}
