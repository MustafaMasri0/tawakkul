package com.tawakkul.core.data

import android.content.Context
import android.icu.util.TimeZone
import com.tawakkul.core.database.di.IoDispatcher
import com.tawakkul.core.model.TranslationSearchText
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Coordinates
import com.tawakkul.core.prayertimes.zoneOrPhones
import dagger.hilt.android.qualifiers.ApplicationContext
import java.lang.ref.SoftReference
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

@Singleton
internal class OfflineCityRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
) : CityRepository {
    @Volatile
    private var loaded = SoftReference<List<String>>(null)

    override suspend fun search(query: String): List<City> = withContext(dispatcher) {
        val words = TranslationSearchText.words(query)
        val sought = words.joinToString("")
        if (sought.isEmpty()) return@withContext emptyList()
        val withoutArticle = withoutArticle(words)
        val matches = Match.entries.associateWith { mutableListOf<String>() }
        for (line in lines()) {
            ensureActive()
            bestMatch(line, sought, withoutArticle)?.let { matches.getValue(it) += line }
        }
        matches.values.flatten().take(MAX_RESULTS).map(::city)
    }

    override suspend fun nearest(coordinates: Coordinates, phoneZone: ZoneId): City = withContext(dispatcher) {
        val byDistance = lines().map { line ->
            val fields = line.split(TAB)
            Nearby(line, fields[COUNTRY], coordinates.kilometersTo(fields.coordinates()))
        }
        val nearest = byDistance.minBy(Nearby::kilometers)
        val phoneCountry = countryOf(phoneZone)
        val acrossTheBorder = nearest.country != phoneCountry && nearest.country !in PhonesUseTheNeighboursZone
        val atHome = byDistance.filter { it.country == phoneCountry }.minByOrNull(Nearby::kilometers)
            ?.takeIf { acrossTheBorder && it.kilometers <= BORDER_KILOMETERS }
        city((atHome ?: nearest).line)
    }

    private fun countryOf(zone: ZoneId): String? = try {
        TimeZone.getRegion(zone.id)
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun withoutArticle(words: List<String>): String {
        val rest = if (words.first() in LatinArticles) words.drop(1) else words
        return rest.joinToString("").removePrefix(ARTICLE)
    }

    private fun lines(): List<String> = loaded.get()
        ?: context.assets.open(CITIES).bufferedReader().use { it.readLines() }.also { loaded = SoftReference(it) }

    private fun bestMatch(line: String, sought: String, withoutArticle: String): Match? {
        val spellings = line.substring(line.lastIndexOf(TAB) + 1)
        if (withoutArticle !in spellings.replace(" ", "")) return null
        return spellings.split('|').mapNotNull { match(sought, withoutArticle, spelling = it) }.minOrNull()
    }

    private fun match(sought: String, withoutArticle: String, spelling: String): Match? {
        val joined = spelling.replace(" ", "")
        return when {
            joined == sought || joined == ARTICLE + sought -> Match.Whole
            withoutArticle.isNotEmpty() && joined == withoutArticle -> Match.WholeWithoutArticle
            joined.startsWith(sought) || joined.startsWith(ARTICLE + sought) -> Match.Start
            hasLaterWord(spelling, sought) -> Match.LaterWord
            withoutArticle.isNotEmpty() && joined.startsWith(withoutArticle) -> Match.StartWithoutArticle
            else -> null
        }
    }

    private fun hasLaterWord(spelling: String, sought: String): Boolean =
        spelling.indices.filter { spelling[it] == ' ' }.any { space ->
            val rest = spelling.substring(space).replace(" ", "")
            rest.startsWith(sought) || rest.startsWith(ARTICLE + sought)
        }

    private fun city(line: String): City {
        val fields = line.split(TAB)
        return City(
            nameEnglish = fields[NAME_ENGLISH],
            nameArabic = fields[NAME_ARABIC],
            country = fields[COUNTRY],
            region = fields[REGION],
            zone = zoneOrPhones(fields[ZONE]),
            coordinates = fields.coordinates(),
        )
    }

    private fun List<String>.coordinates() = Coordinates(this[LATITUDE].toDouble(), this[LONGITUDE].toDouble())

    private enum class Match { Whole, WholeWithoutArticle, Start, LaterWord, StartWithoutArticle }

    private class Nearby(val line: String, val country: String, val kilometers: Double)

    private companion object {
        const val CITIES = "cities.tsv"
        const val TAB = '\t'
        const val ARTICLE = "ال"
        const val MAX_RESULTS = 50
        const val BORDER_KILOMETERS = 150

        val LatinArticles = setOf("al", "el")
        val PhonesUseTheNeighboursZone = setOf("", "PS", "XK", "EH")

        const val NAME_ENGLISH = 0
        const val NAME_ARABIC = 1
        const val COUNTRY = 2
        const val REGION = 3
        const val ZONE = 4
        const val LATITUDE = 5
        const val LONGITUDE = 6
    }
}
