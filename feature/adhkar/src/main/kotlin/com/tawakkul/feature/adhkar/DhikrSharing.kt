package com.tawakkul.feature.adhkar

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.getSystemService
import com.tawakkul.core.designsystem.component.isArabic
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun rememberDhikrSharing(snackbars: SnackbarHostState): DhikrSharing {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val scope = rememberCoroutineScope()
    return remember(context, locale, snackbars) { DhikrSharing(context, locale, snackbars, scope) }
}

internal class DhikrSharing(
    private val context: Context,
    private val locale: Locale,
    private val snackbars: SnackbarHostState,
    private val scope: CoroutineScope,
) {
    private val wording = PassageWording(context.resources, locale)

    fun copy(dhikr: DhikrUi) {
        val clipboard = context.getSystemService<ClipboardManager>() ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.adhkar_clip_label), quote(dhikr)))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            scope.launch { snackbars.showSnackbar(context.getString(R.string.adhkar_copied)) }
        }
    }

    fun share(dhikr: DhikrUi) {
        val send = Intent(Intent.ACTION_SEND).setType(PLAIN_TEXT).putExtra(Intent.EXTRA_TEXT, quote(dhikr))
        context.startActivity(
            Intent.createChooser(send, context.getString(R.string.adhkar_share_title))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun quote(dhikr: DhikrUi) = dhikrQuote(
        dhikr = dhikr,
        isArabic = locale.isArabic,
        book = context.getString(R.string.adhkar_book),
        reference = wording::reference,
        meaning = wording::meaning,
    )

    private companion object {
        const val PLAIN_TEXT = "text/plain"
    }
}
