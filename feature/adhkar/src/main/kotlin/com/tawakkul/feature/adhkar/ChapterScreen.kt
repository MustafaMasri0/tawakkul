package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import com.tawakkul.core.designsystem.component.ScreenTopBar

@Composable
internal fun ChapterScreen(state: ChapterUiState, actions: AdhkarSetActions, modifier: Modifier = Modifier) {
    val ready = state as? ChapterUiState.Ready
    var page by remember { mutableIntStateOf(0) }
    var showsTextSize by rememberSaveable { mutableStateOf(false) }
    val shown = ready?.takeUnless { it.isPlain }?.dhikr?.getOrNull(page)
    val title = ready?.title?.inUiLanguage().orEmpty()
    val snackbars = remember { SnackbarHostState() }
    val sharing = rememberDhikrSharing(snackbars)
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbars) },
        topBar = {
            ScreenTopBar(
                title = title,
                onBack = actions.onBack,
                field = { TwoLineTitle(title) },
                actions = {
                    if (ready != null) {
                        shown?.let {
                            FavoriteButton(it.isFavorite, onFavorite = { kept ->
                                actions.onFavorite(it.dhikr.id, kept)
                            })
                        }
                        OverflowMenu(
                            readingChoices(ready, shown, actions, sharing, ready.canCount) { showsTextSize = true },
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (ready != null) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (ready.isPlain) {
                    PlainReading(ready, actions, sharing, onPageChange = { page = it })
                } else {
                    CountedReading(ready, actions, onPageChange = { page = it })
                }
            }
        }
        if (ready != null && showsTextSize) {
            TextSizeSheet(
                size = ready.settings.textSize,
                onSizeChange = { size -> actions.onSettingsChange { it.copy(textSize = size) } },
                onDismiss = { showsTextSize = false },
            )
        }
    }
}

@Composable
private fun TwoLineTitle(title: String) {
    val style = MaterialTheme.typography.titleMedium
    val density = LocalDensity.current
    val twoLinesFit = Density(density.density, density.fontScale.coerceAtMost(LARGEST_TITLE_SCALE))
    CompositionLocalProvider(LocalDensity provides twoLinesFit) {
        Text(
            text = title,
            style = style,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * SMALLEST, maxFontSize = style.fontSize),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
    }
}

private const val LARGEST_TITLE_SCALE = 1.2f
private const val SMALLEST = 0.75f
