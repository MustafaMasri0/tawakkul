package com.tawakkul.feature.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.getSystemService
import com.tawakkul.core.designsystem.component.formatNumber
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseTranslation
import com.tawakkul.core.quran.PageInteraction
import com.tawakkul.core.quran.VerseAccessibilityAction
import com.tawakkul.core.quran.surahName
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun rememberVerseSharing(surahs: List<Surah>, snackbars: SnackbarHostState): VerseSharing {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val scope = rememberCoroutineScope()
    return remember(context, locale, surahs, snackbars) { VerseSharing(context, locale, surahs, snackbars, scope) }
}

internal class VerseSharing(
    private val context: Context,
    private val locale: Locale,
    private val surahs: List<Surah>,
    private val snackbars: SnackbarHostState,
    private val scope: CoroutineScope,
) {
    fun copy(selection: VerseSelection) = copy(quote(selection))

    fun share(selection: VerseSelection) = share(quote(selection))

    fun copy(verse: VerseKey, text: String, translation: VerseTranslation?) =
        copy(quote(listOf(verse to text), listOfNotNull(translation)))

    fun share(verse: VerseKey, text: String, translation: VerseTranslation?) =
        share(quote(listOf(verse to text), listOfNotNull(translation)))

    private fun quote(selection: VerseSelection) = quote(
        verses = selection.verses.map { it.key to it.textUthmani },
        translations = selection.verses.mapNotNull { selection.translations[it.key] },
    )

    private fun quote(verses: List<Pair<VerseKey, String>>, translations: List<VerseTranslation>): String {
        val first = verses.first().first
        val last = verses.last().first
        val surah = surahs.first { it.number == first.surah }
        val reference = context.getString(
            R.string.reader_quote_reference,
            surahName(surah, locale),
            number(first.surah),
            ayahs(first.ayah, last.ayah),
        )
        return verseQuote(verses, reference, translations, ::ayahs)
    }

    private fun ayahs(first: Int, last: Int): String = if (first == last) {
        number(first)
    } else {
        context.getString(R.string.reader_ayah_range, number(first), number(last))
    }

    private fun number(value: Int) = formatNumber(value, locale)

    private fun copy(text: String) {
        val clipboard = context.getSystemService<ClipboardManager>() ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.reader_clip_label), text))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            scope.launch { snackbars.showSnackbar(context.getString(R.string.reader_copied)) }
        }
    }

    private fun share(text: String) {
        val send = Intent(Intent.ACTION_SEND).setType(PLAIN_TEXT).putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(
            Intent.createChooser(send, context.getString(R.string.reader_share_title))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private companion object {
        const val PLAIN_TEXT = "text/plain"
    }
}

@Composable
internal fun pageInteraction(
    state: ReaderUiState.Ready,
    actions: ReaderActions,
    sharing: VerseSharing,
    tapsWords: Boolean,
    onToggleBars: () -> Unit,
): PageInteraction {
    val play = stringResource(R.string.reader_action_play_from_here)
    val bookmark = stringResource(R.string.reader_action_bookmark)
    val removeBookmark = stringResource(R.string.reader_remove_bookmark)
    val copy = stringResource(R.string.reader_action_copy)
    val share = stringResource(R.string.reader_action_share)
    val bookmarked = state.bookmarkedVerses
    val pages by rememberUpdatedState(state.pages)
    val translations by rememberUpdatedState(state.translations)
    val toggleBars by rememberUpdatedState(onToggleBars)
    val verseText = { verse: VerseKey -> pages.values.firstNotNullOfOrNull { it.verseTexts[verse] }.orEmpty() }
    val translation = { verse: VerseKey -> translations.values.firstNotNullOfOrNull { it[verse] } }
    val verseActions = remember(actions, sharing, bookmarked, play, bookmark, removeBookmark, copy, share) {
        listOf(
            VerseAccessibilityAction(label = { play }, onAction = { actions.listening.onPlayVerses(it, null) }),
            VerseAccessibilityAction(
                label = { if (it in bookmarked) removeBookmark else bookmark },
                onAction = actions.onToggleVerseBookmark,
            ),
            VerseAccessibilityAction(label = { copy }, onAction = { sharing.copy(it, verseText(it), translation(it)) }),
            VerseAccessibilityAction(label = {
                share
            }, onAction = { sharing.share(it, verseText(it), translation(it)) }),
        )
    }
    val extending = state.extending
    return remember(extending, actions, tapsWords, verseActions) {
        PageInteraction(
            selecting = extending,
            onTap = { if (!extending) toggleBars() },
            onSelectVerse = actions.onSelectVerse,
            onTapWord = actions.listening.onTapWord.takeIf { tapsWords },
            verseActions = verseActions,
        )
    }
}

internal fun verseActions(selection: VerseSelection, actions: ReaderActions, sharing: VerseSharing) = VerseActions(
    onPlay = {
        actions.listening.play(selection)
        actions.onClearSelection()
    },
    onToggleBookmark = { selection.single?.let { actions.onToggleVerseBookmark(it.key) } },
    onCopy = {
        sharing.copy(selection)
        actions.onClearSelection()
    },
    onShare = {
        sharing.share(selection)
        actions.onClearSelection()
    },
    onSelectMore = actions.onExtendSelection,
    onDismiss = actions.onClearSelection,
)
