package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.Prayer
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class IqamaRule(val minutes: Map<Prayer, Int>?, val khutbah: LocalTime?)

class IqamaTimes private constructor(val updated: LocalDate, private val entries: List<Entry>) {
    fun ruleFor(country: String, date: LocalDate): IqamaRule? {
        val entry = entries.filter { it.country == country && it.covers(date) }
            .maxByOrNull { if (it.isDated) 1 else 0 }
        return entry?.let { IqamaRule(it.minutes, it.khutbah) }
    }

    private class Entry(line: Line) {
        val country = line.country
        val minutes = line.iqama?.byPrayer
        val khutbah: LocalTime? = line.khutbah?.let(LocalTime::parse)
        private val from: LocalDate? = line.from?.let(LocalDate::parse)
        private val to: LocalDate? = line.to?.let(LocalDate::parse)

        val isDated get() = from != null || to != null

        init {
            require(country.length == 2 && country.all(Char::isUpperCase)) { "$country is not a country code" }
            require(line.source.startsWith("https://")) { "$country has no source link" }
            require(minutes != null || khutbah != null) { "$country has no times" }
            require(minutes.orEmpty().values.all { it in SensibleMinutes }) { "$country has odd iqama minutes" }
            require(khutbah == null || khutbah in SensibleKhutbah) { "$country has an odd khutbah time" }
            require(from == null || to == null || from <= to) { "$country has a period that ends before it starts" }
        }

        fun covers(date: LocalDate) = (from == null || date >= from) && (to == null || date <= to)
    }

    @Serializable
    private data class File(val updated: String, val countries: List<Line>)

    @Serializable
    private data class Line(
        val country: String,
        val iqama: Minutes? = null,
        val khutbah: String? = null,
        val from: String? = null,
        val to: String? = null,
        val source: String,
    )

    @Serializable
    private data class Minutes(val fajr: Int, val dhuhr: Int, val asr: Int, val maghrib: Int, val isha: Int) {
        val byPrayer
            get() = mapOf(
                Prayer.Fajr to fajr,
                Prayer.Dhuhr to dhuhr,
                Prayer.Asr to asr,
                Prayer.Maghrib to maghrib,
                Prayer.Isha to isha,
            )
    }

    companion object {
        val None = IqamaTimes(LocalDate.MIN, emptyList())

        private val SensibleMinutes = 1..60
        private val SensibleKhutbah = LocalTime.of(11, 0)..LocalTime.of(14, 30)
        private val Format = Json { ignoreUnknownKeys = true }

        fun parse(json: String): IqamaTimes = try {
            val file = Format.decodeFromString<File>(json)
            IqamaTimes(LocalDate.parse(file.updated), file.countries.map(::Entry))
        } catch (error: DateTimeException) {
            throw IllegalArgumentException("Odd date or time in the iqama file", error)
        }
    }
}
