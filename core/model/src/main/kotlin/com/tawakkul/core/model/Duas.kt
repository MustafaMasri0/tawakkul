package com.tawakkul.core.model

enum class DuaCollection { Quran, Prophets, Sunnah }

enum class DuaOwner {
    Adam,
    Nuh,
    Ibrahim,
    IbrahimAndIsmail,
    Lut,
    Yusuf,
    Ayyub,
    Shuayb,
    Musa,
    Sulayman,
    Yunus,
    Zakariyya,
    Isa,
}

data class QuranDua(val verses: DhikrPart.Verses, val owner: DuaOwner? = null)

object Duas {
    val ofTheQuran: List<QuranDua> = listOf(
        dua(surah = 1, ayahs = 6..7),
        dua(surah = 2, ayahs = 201..201, firstWord = 4),
        dua(surah = 2, ayahs = 250..250, firstWord = 6),
        dua(surah = 2, ayahs = 286..286, firstWord = 13),
        dua(surah = 3, ayahs = 8..8),
        dua(surah = 3, ayahs = 16..16, firstWord = 3),
        dua(surah = 3, ayahs = 26..27, firstWord = 2),
        dua(surah = 3, ayahs = 53..53),
        dua(surah = 3, ayahs = 147..147, firstWord = 7),
        dua(surah = 3, ayahs = 191..194, firstWord = 13),
        dua(surah = 7, ayahs = 126..126, firstWord = 11),
        dua(surah = 10, ayahs = 85..86, firstWord = 5),
        dua(surah = 17, ayahs = 24..24, firstWord = 8),
        dua(surah = 17, ayahs = 80..80, firstWord = 2),
        dua(surah = 18, ayahs = 10..10, firstWord = 7),
        dua(surah = 20, ayahs = 114..114, firstWord = 15),
        dua(surah = 23, ayahs = 97..98, firstWord = 2),
        dua(surah = 23, ayahs = 109..109, firstWord = 7),
        dua(surah = 23, ayahs = 118..118, firstWord = 2),
        dua(surah = 25, ayahs = 65..66, firstWord = 3),
        dua(surah = 25, ayahs = 74..74, firstWord = 3),
        dua(surah = 46, ayahs = 15..15, firstWord = 22),
        dua(surah = 59, ayahs = 10..10, firstWord = 6),
        dua(surah = 66, ayahs = 8..8, firstWord = 35),
        dua(surah = 66, ayahs = 11..11, firstWord = 10),
    )

    val ofTheProphets: List<QuranDua> = listOf(
        dua(surah = 7, ayahs = 23..23, firstWord = 2, owner = DuaOwner.Adam),
        dua(surah = 11, ayahs = 47..47, firstWord = 2, owner = DuaOwner.Nuh),
        dua(surah = 23, ayahs = 29..29, firstWord = 2, owner = DuaOwner.Nuh),
        dua(surah = 71, ayahs = 28..28, owner = DuaOwner.Nuh),
        dua(surah = 14, ayahs = 40..41, owner = DuaOwner.Ibrahim),
        dua(surah = 26, ayahs = 83..85, owner = DuaOwner.Ibrahim),
        dua(surah = 37, ayahs = 100..100, owner = DuaOwner.Ibrahim),
        dua(surah = 60, ayahs = 4..5, firstWord = 46, owner = DuaOwner.Ibrahim),
        dua(surah = 2, ayahs = 127..128, firstWord = 8, owner = DuaOwner.IbrahimAndIsmail),
        dua(surah = 29, ayahs = 30..30, firstWord = 2, owner = DuaOwner.Lut),
        dua(surah = 12, ayahs = 101..101, owner = DuaOwner.Yusuf),
        dua(surah = 21, ayahs = 83..83, firstWord = 5, owner = DuaOwner.Ayyub),
        dua(surah = 7, ayahs = 89..89, firstWord = 34, owner = DuaOwner.Shuayb),
        dua(surah = 7, ayahs = 151..151, firstWord = 2, owner = DuaOwner.Musa),
        dua(surah = 20, ayahs = 25..28, firstWord = 2, owner = DuaOwner.Musa),
        dua(surah = 28, ayahs = 16..16, firstWord = 2, lastWord = 7, owner = DuaOwner.Musa),
        dua(surah = 28, ayahs = 21..21, firstWord = 6, owner = DuaOwner.Musa),
        dua(surah = 28, ayahs = 24..24, firstWord = 8, owner = DuaOwner.Musa),
        dua(surah = 27, ayahs = 19..19, firstWord = 6, owner = DuaOwner.Sulayman),
        dua(surah = 21, ayahs = 87..87, firstWord = 15, owner = DuaOwner.Yunus),
        dua(surah = 3, ayahs = 38..38, firstWord = 6, owner = DuaOwner.Zakariyya),
        dua(surah = 21, ayahs = 89..89, firstWord = 5, owner = DuaOwner.Zakariyya),
        dua(surah = 5, ayahs = 114..114, firstWord = 5, owner = DuaOwner.Isa),
    )

    val ofTheSunnah: List<Int> = listOf(
        460, 470, 560, 570, 580, 590, 600, 620, 790, 840, 1160, 1200, 1210, 1220, 1230, 1360, 1390, 2030,
    )

    fun count(collection: DuaCollection): Int = when (collection) {
        DuaCollection.Quran -> ofTheQuran.size
        DuaCollection.Prophets -> ofTheProphets.size
        DuaCollection.Sunnah -> ofTheSunnah.size
    }

    private fun dua(
        surah: Int,
        ayahs: IntRange,
        firstWord: Int? = null,
        lastWord: Int? = null,
        owner: DuaOwner? = null,
    ) = QuranDua(DhikrPart.Verses(VerseRange(surah, ayahs.first, ayahs.last), firstWord, lastWord), owner)
}
