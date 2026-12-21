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
import com.tawakkul.core.quran.PageInteraction
import com.tawakkul.core.quran.VerseAccessibilityAction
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

    fun copy(verse: VerseKey, text: String) = copy(quote(listOf(verse to text)))

    fun share(verse: VerseKey, text: String) = share(quote(listOf(verse to text)))

    private fun quote(selection: VerseSelection) = quote(selection.verses.map { it.key to it.textUthmani })

    private fun quote(verses: List<Pair<VerseKey, String>>): String {
        val first = verses.first().first
        val last = verses.last().first
        val surah = surahs.first { it.number == first.surah }
        val name = if (locale.language == ARABIC) surah.nameArabic else surah.nameEnglish
        val ayahs = if (first == last) {
            number(first.ayah)
        } else {
            context.getString(R.string.reader_ayah_range, number(first.ayah), number(last.ayah))
        }
        val reference = context.getString(R.string.reader_quote_reference, name, number(first.surah), ayahs)
        return verseQuote(verses, reference)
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
        const val ARABIC = "ar"
        const val PLAIN_TEXT = "text/plain"
    }
}

@Composable
internal fun pageInteraction(
    state: ReaderUiState.Ready,
    actions: ReaderActions,
    sharing: VerseSharing,
    extending: Boolean,
    onToggleBars: () -> Unit,
): PageInteraction {
    val bookmark = stringResource(R.string.reader_action_bookmark)
    val removeBookmark = stringResource(R.string.reader_remove_bookmark)
    val copy = stringResource(R.string.reader_action_copy)
    val share = stringResource(R.string.reader_action_share)
    val bookmarked by rememberUpdatedState(state.bookmarkedVerses)
    val pages by rememberUpdatedState(state.pages)
    val toggleBars by rememberUpdatedState(onToggleBars)
    val verseText = { verse: VerseKey -> pages.values.firstNotNullOfOrNull { it.verseTexts[verse] }.orEmpty() }
    val verseActions = remember(actions, sharing, bookmark, removeBookmark, copy, share) {
        listOf(
            VerseAccessibilityAction(
                label = { if (it in bookmarked) removeBookmark else bookmark },
                onAction = actions.onToggleVerseBookmark,
            ),
            VerseAccessibilityAction(label = { copy }, onAction = { sharing.copy(it, verseText(it)) }),
            VerseAccessibilityAction(label = { share }, onAction = { sharing.share(it, verseText(it)) }),
        )
    }
    return remember(extending, actions, verseActions) {
        PageInteraction(
            selecting = extending,
            onTap = { if (!extending) toggleBars() },
            onSelectVerse = actions.onSelectVerse,
            verseActions = verseActions,
        )
    }
}

@Composable
internal fun SelectionSheet(
    selection: VerseSelection,
    bookmarked: Boolean,
    actions: ReaderActions,
    sharing: VerseSharing,
) {
    VerseActionsSheet(
        selection = selection,
        bookmarked = bookmarked,
        actions = VerseActions(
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
        ),
    )
}
