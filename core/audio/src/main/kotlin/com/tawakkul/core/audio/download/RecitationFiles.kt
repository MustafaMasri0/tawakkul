package com.tawakkul.core.audio.download

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import com.tawakkul.core.audio.Basmala
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.addressOf
import com.tawakkul.core.audio.opensWithBasmala
import com.tawakkul.core.model.VerseKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.Locale
import javax.inject.Inject

internal data class VerseFile(val address: String, val file: File, val basmala: Boolean = false)

internal data class StoredSurah(val bytes: Long, val missing: Int, val now: Boolean)

@Suppress("TooManyFunctions")
internal class RecitationFiles @Inject constructor(@ApplicationContext private val context: Context) {
    private val root get() = File(context.filesDir, "recitations")

    @get:SuppressLint("UsableSpace")
    val freeSpace: Long get() = context.filesDir.usableSpace

    fun requested(): List<SurahRecitation> = Recitation.entries.flatMap { recitation ->
        recitation.folder().list().orEmpty().mapNotNull(String::toIntOrNull).sorted()
            .map { SurahRecitation(recitation, it) }
    }

    fun request(surah: SurahRecitation) {
        surah.openFolder()
    }

    fun allowOnAnyNetwork(surah: SurahRecitation) {
        File(surah.openFolder(), ANY_NETWORK).createNewFile()
    }

    fun stored(surah: SurahRecitation, verseCount: Int): StoredSurah {
        val saved = surah.folder().listFiles().orEmpty()
        val verses = saved.filter { it.extension == AUDIO }
        val basmalaMissing = surah.needsBasmala() && !surah.recitation.basmala().exists()
        return StoredSurah(
            bytes = verses.sumOf(File::length),
            missing = verseCount - verses.size + if (basmalaMissing) 1 else 0,
            now = saved.any { it.name == ANY_NETWORK },
        )
    }

    fun missing(surah: SurahRecitation, verseCount: Int): List<VerseFile> {
        val recitation = surah.recitation
        surah.openFolder()
        val basmala = VerseFile(recitation.addressOf(Basmala), recitation.basmala(), basmala = true)
        val verses = (1..verseCount).map { ayah ->
            VerseFile(recitation.addressOf(VerseKey(surah.surah, ayah)), surah.verse(ayah))
        }
        return (listOfNotNull(basmala.takeIf { surah.needsBasmala() }) + verses).filterNot { it.file.exists() }
    }

    fun remove(surahs: Collection<SurahRecitation>) {
        surahs.forEach { it.folder().deleteRecursively() }
        val kept = requested().mapTo(mutableSetOf()) { it.recitation }
        surahs.map { it.recitation }.toSet().minus(kept).forEach { it.folder().deleteRecursively() }
    }

    fun savedCopyOf(address: Uri): File? {
        val recitation = Recitation.entries.find { it.folder == address.pathSegments.dropLast(1).lastOrNull() }
        val name = address.lastPathSegment?.substringBefore('.')?.takeIf { it.length == 2 * DIGITS }
        val surah = name?.take(DIGITS)?.toIntOrNull()
        val ayah = name?.drop(DIGITS)?.toIntOrNull()
        if (recitation == null || surah == null || ayah == null) return null
        return listOfNotNull(
            SurahRecitation(recitation, surah).verse(ayah),
            recitation.basmala().takeIf { VerseKey(surah, ayah) == Basmala },
        ).firstOrNull(File::exists)
    }

    private fun Recitation.folder() = File(root, folder)

    private fun Recitation.basmala() = File(folder(), "basmala.$AUDIO")

    private fun SurahRecitation.folder() = File(recitation.folder(), surah.padded())

    private fun SurahRecitation.openFolder() = folder().also {
        if (!it.mkdirs() && !it.isDirectory) throw IOException("no room for $it")
    }

    private fun SurahRecitation.verse(ayah: Int) = File(folder(), "${ayah.padded()}.$AUDIO")

    private fun SurahRecitation.needsBasmala() = VerseKey(surah, 1).opensWithBasmala()

    private fun Int.padded() = "%0${DIGITS}d".format(Locale.ROOT, this)

    private companion object {
        const val DIGITS = 3
        const val AUDIO = "mp3"
        const val ANY_NETWORK = "any-network"
    }
}
