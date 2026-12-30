package com.tawakkul.feature.adhkar

import androidx.compose.runtime.Composable
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.DuaCollection
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.SetProgress
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [35])
class AdhkarScreenshotTest(private val language: String, private val mode: ReadingMode) {
    private val finished = AdhkarFixtures.progress(isMarkedDone = true)
    private val underWay = AdhkarFixtures.progress(said = mapOf(661 to 2)).copy(place = 661)

    @Test
    fun page() = capture("page") { Page(AdhkarFixtures.progress(AdhkarSet.Evening)) }

    @Test
    fun pageWithAFinishedMoment() = capture("page_finished") { Page(finished) }

    @Test
    @Config(qualifiers = "w360dp-h1000dp-xhdpi")
    fun pageAtTheLargestText() {
        RuntimeEnvironment.setFontScale(2f)
        capture("page_largest") { Page(AdhkarFixtures.progress(AdhkarSet.AfterPrayer, prayer = Prayer.Dhuhr)) }
    }

    @Test
    fun counting() = capture("counting") { SetPage(underWay) }

    @Test
    fun complete() = capture("complete") { SetPage(AdhkarFixtures.progress(said = mapOf(661 to 3))) }

    @Test
    fun endWithTheStar() = capture("end") { SetPage(finished) }

    @Test
    fun endOfTheSleepSet() = capture("end_sleep") {
        SetPage(AdhkarFixtures.progress(AdhkarSet.Sleep, isMarkedDone = true))
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun endOfTheSleepSetAtTheLargestText() {
        RuntimeEnvironment.setFontScale(2f)
        capture("end_sleep_largest") { SetPage(AdhkarFixtures.progress(AdhkarSet.Sleep, isMarkedDone = true)) }
    }

    @Test
    fun duaCollections() = capture("duas") { DuaCollectionsScreen(onOpen = {}, onBack = {}) }

    @Test
    fun duasFromTheBook() = capture("duas_sunnah") {
        DuaCollectionScreen(
            state = DuaCollectionUiState.Ready(
                DuaCollection.Sunnah,
                AdhkarFixtures.dhikr.map {
                    DuaUi.FromBook(DhikrUi(it), BookText("دعاء السجود", "Du'a in prostration"))
                },
                AdhkarSettings(),
            ),
            onBack = {},
            onSettingsChange = {},
            passageActions = PassageActions(),
        )
    }

    @Test
    fun onOnePage() = capture("one_page") { SetPage(underWay, AdhkarSettings(plainReading = true)) }

    @Test
    fun countingAtTheLargestText() {
        RuntimeEnvironment.setFontScale(2f)
        capture("counting_largest") {
            SetPage(underWay.copy(place = 662), AdhkarSettings(textSize = 36, transliteration = true))
        }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land-xhdpi")
    fun countingInLandscape() = capture("counting_landscape") { SetPage(underWay) }

    @Composable
    private fun Page(moment: SetProgress) = AdhkarScreen(
        state = AdhkarUiState.Ready(
            moment = moment,
            minutesLeft = 10,
            sets = listOf(
                finished,
                AdhkarFixtures.progress(AdhkarSet.Evening),
                underWay.copy(set = AdhkarSet.AfterPrayer),
                AdhkarFixtures.progress(AdhkarSet.Sleep),
            ),
            favorites = 12,
        ),
        onOpen = {},
        onBack = {},
    )

    @Composable
    private fun SetPage(progress: SetProgress, settings: AdhkarSettings = AdhkarSettings()) =
        AdhkarSetScreen(AdhkarFixtures.ready(progress, settings), AdhkarSetActions())

    private fun capture(name: String, content: @Composable () -> Unit) = captureLook(name, language, mode, content)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun looks(): List<Array<Any>> =
            listOf(arrayOf<Any>("en", ReadingMode.Light), arrayOf<Any>("ar", ReadingMode.Dark))
    }
}
