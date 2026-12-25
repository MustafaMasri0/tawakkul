package com.tawakkul.feature.reciters

internal data class SurahDownloadsActions(
    val onBack: () -> Unit = {},
    val onDownload: (surah: Int) -> Unit = {},
    val onDownloadAll: () -> Unit = {},
    val onDownloadNow: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRemove: (surah: Int) -> Unit = {},
    val onCancelAll: () -> Unit = {},
    val onDeleteAll: () -> Unit = {},
)
