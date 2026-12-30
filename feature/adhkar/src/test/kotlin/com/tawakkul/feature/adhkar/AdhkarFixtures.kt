package com.tawakkul.feature.adhkar

import com.tawakkul.core.model.AdhkarChapter
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrCount
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.SetDhikr
import com.tawakkul.core.model.SetProgress
import com.tawakkul.core.testing.FakeAdhkarRepository

internal object AdhkarFixtures {
    val forgiveness = dhikr(
        id = 661,
        count = DhikrCount(3),
        arabic = "أَسْتَغْفِرُ اللَّهَ",
        transliteration = "Astaghfirullāh",
        translation = "I seek the forgiveness of Allah.",
        note = BookText("(ثَلاَثَاً)", "(Three times)."),
    )

    val peace = dhikr(
        id = 662,
        count = DhikrCount(1),
        arabic = "اللَّهُمَّ أَنْتَ السَّلاَمُ، وَمِنْكَ السَّلاَمُ، تَبَارَكْتَ يَا ذَا الْجَلاَلِ وَالْإِكْرَامِ",
        transliteration = "Allāhumma antas-salām, wa minkas-salām, tabārakta yā dhal-jalāli wal-ikrām.",
        translation = "O Allah, You are As-Salām and from You is all peace, " +
            "blessed are You, O Owner of majesty and honor.",
        virtue = BookText("فضل هذا الذكر كما جاء في الكتاب.", "The virtue of this dhikr as the book gives it."),
    )

    val tenOrOnce = dhikr(
        id = 920,
        count = DhikrCount(full = 10, enough = 1),
        arabic = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، " +
            "لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
        transliteration = "La ilāha illallāh wahdahu la sharīka lah.",
        translation = "There is no god but Allah alone, with no partner.",
    )

    val dhikr = listOf(forgiveness, peace, tenOrOnce)

    val chapters = listOf(
        AdhkarChapter(1, BookText("أذكار الاستيقاظ من النوم", "Remembrance upon waking"), isCounted = true),
        AdhkarChapter(27, BookText("أذكار الصباح والمساء", "Remembrance of the morning and evening"), isCounted = true),
        AdhkarChapter(
            129,
            BookText("الاستغفار والتوبة", "Seeking forgiveness and repentance to Allah"),
            isCounted = false,
        ),
    )

    val waking = forgiveness.copy(id = 10, chapter = 1)

    val sneezing = peace.copy(id = 20, chapter = 1)

    val reading = peace.copy(id = 1290, chapter = 129, count = null, virtue = null)

    val book get() = FakeAdhkarRepository(chapters, dhikr + waking + sneezing + reading, sets)

    val sets = AdhkarSet.entries.associateWith { dhikr.map { SetDhikr(it) } }

    fun progress(
        set: AdhkarSet = AdhkarSet.Morning,
        said: Map<Int, Int> = emptyMap(),
        isMarkedDone: Boolean = false,
        prayer: Prayer? = null,
    ) = SetProgress(set, sets.getValue(set), said, isMarkedDone = isMarkedDone, prayer = prayer)

    fun ready(
        progress: SetProgress = progress(),
        settings: AdhkarSettings = AdhkarSettings(),
        next: AdhkarSet? = null,
        asks: Asks = Asks(),
    ) = AdhkarSetUiState.Ready(
        progress = progress,
        dhikr = progress.dhikr.map { DhikrUi(it.dhikr, progress.timesSaid(it), progress.isSaid(it)) },
        settings = settings,
        next = next,
        asks = asks,
    )

    private fun dhikr(
        id: Int,
        count: DhikrCount,
        arabic: String,
        transliteration: String,
        translation: String,
        note: BookText? = null,
        virtue: BookText? = null,
    ) = Dhikr(
        id = id,
        chapter = 27,
        parts = listOfNotNull(DhikrPart.Words(arabic, transliteration, translation), note?.let(DhikrPart::Note)),
        count = count,
        source = BookText("مسلم، ١/ ٤١٤، برقم ٥٩١.", "Narrated by Muslim, 1/414, no. 591."),
        virtue = virtue,
    )
}
