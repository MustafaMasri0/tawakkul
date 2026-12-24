package com.tawakkul.core.audio.download

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceUtil
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.addressOf
import com.tawakkul.core.audio.savedOrRemoteAudio
import com.tawakkul.core.model.VerseKey
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SavedAudioTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val host = FakeAudioHost()
    private val audio = savedOrRemoteAudio(
        context,
        RecitationFiles(context),
        DefaultDataSource.Factory(context, host),
    )

    @Test
    fun playsTheSavedVerse() {
        save("Husary_128kbps/112/002.mp3")

        assertEquals(SAVED, read(Recitation.Husary, VerseKey(112, 2)))
        assertEquals(emptyList<String>(), host.asked)
    }

    @Test
    fun streamsWhatIsNotSaved() {
        save("Husary_128kbps/112/002.mp3")

        read(Recitation.Husary, VerseKey(112, 3))
        read(Recitation.HusaryTeaching, VerseKey(112, 2))

        assertEquals(listOf("112003", "112002"), host.asked)
    }

    @Test
    fun theSavedBasmalaOpensASurahOffline() {
        save("Husary_128kbps/basmala.mp3")

        assertEquals(SAVED, read(Recitation.Husary, VerseKey(1, 1)))
    }

    private fun read(recitation: Recitation, verse: VerseKey): String {
        val source = audio.createDataSource()
        source.open(DataSpec.Builder().setUri(recitation.addressOf(verse)).build())
        return String(DataSourceUtil.readToEnd(source)).also { source.close() }
    }

    private fun save(path: String) = File(context.filesDir, "recitations/$path").run {
        parentFile?.mkdirs()
        writeText(SAVED)
    }

    private companion object {
        const val SAVED = "saved"
    }
}
