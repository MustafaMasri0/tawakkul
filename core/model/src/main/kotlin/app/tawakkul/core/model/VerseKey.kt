package app.tawakkul.core.model

import kotlinx.serialization.Serializable

@Serializable
data class VerseKey(val surah: Int, val ayah: Int) {
    init {
        require(surah in SURAHS) { "surah $surah is outside $SURAHS" }
        require(ayah >= 1) { "ayah $ayah must be at least 1" }
    }

    override fun toString(): String = "$surah:$ayah"

    companion object {
        val SURAHS = 1..114

        fun parse(value: String): VerseKey {
            val (surah, ayah) = value.split(':').map(String::toInt)
            return VerseKey(surah, ayah)
        }
    }
}
