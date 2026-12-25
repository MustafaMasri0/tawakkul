package com.tawakkul.core.data

import android.content.Context
import com.tawakkul.core.database.di.IoDispatcher
import com.tawakkul.core.model.TranslationSearchText
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Coordinates
import com.tawakkul.core.prayertimes.zoneOrPhones
import dagger.hilt.android.qualifiers.ApplicationContext
import java.lang.ref.SoftReference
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
        val sought = TranslationSearchText.words(query).joinToString(" ")
        if (sought.isEmpty()) return@withContext emptyList()
        val matches = Match.entries.associateWith { mutableListOf<String>() }
        for (line in lines()) {
            ensureActive()
            bestMatch(line, sought)?.let { matches.getValue(it) += line }
        }
        matches.values.flatten().take(MAX_RESULTS).map(::city)
    }

    override suspend fun nearest(coordinates: Coordinates): City = withContext(dispatcher) {
        lines().map {
            it to it.split(TAB).coordinates()
        }.minBy { coordinates.kilometersTo(it.second) }.first.let(::city)
    }

    private fun lines(): List<String> = loaded.get()
        ?: context.assets.open(CITIES).bufferedReader().use { it.readLines() }.also { loaded = SoftReference(it) }

    private fun bestMatch(line: String, sought: String): Match? {
        val spellings = line.substring(line.lastIndexOf(TAB) + 1)
        if (sought !in spellings) return null
        return spellings.split('|').mapNotNull { match(sought, spelling = it) }.minOrNull()
    }

    private fun match(sought: String, spelling: String): Match? = when {
        spelling == sought || spelling == ARTICLE + sought -> Match.Whole
        spelling.startsWith(sought) || spelling.startsWith(ARTICLE + sought) -> Match.Start
        " $sought" in spelling || " $ARTICLE$sought" in spelling -> Match.LaterWord
        else -> null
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

    private enum class Match { Whole, Start, LaterWord }

    private companion object {
        const val CITIES = "cities.tsv"
        const val TAB = '\t'
        const val ARTICLE = "ال"
        const val MAX_RESULTS = 50

        const val NAME_ENGLISH = 0
        const val NAME_ARABIC = 1
        const val COUNTRY = 2
        const val REGION = 3
        const val ZONE = 4
        const val LATITUDE = 5
        const val LONGITUDE = 6
    }
}
