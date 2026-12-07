package org.quranreviewer.app.data

import android.content.Context
import org.quranreviewer.matcher.ArabicNormalizer
import org.quranreviewer.matcher.Ayah
import org.quranreviewer.matcher.AyahIndex
import org.quranreviewer.matcher.AyahRef
import org.quranreviewer.matcher.HeardWord

data class Surah(val number: Int, val nameEn: String, val nameAr: String, val ayahCount: Int)

/**
 * The Tanzil Uthmani text, bundled in assets as "surah|ayah|text" lines.
 *
 * Tanzil writes the basmala at the start of ayah 1 of every surah except Al-Fatihah
 * (where it is ayah 1 itself) and At-Tawbah (which has none). It is not part of that
 * ayah, so it is removed here, and a basmala the person recites before ayah 1 is ignored.
 */
class QuranText private constructor(private val ayahs: Map<Int, List<Ayah>>) {

    val surahs: List<Surah> = (1..114).map { n ->
        Surah(n, SurahNames.transliterated[n - 1], SurahNames.arabic[n - 1], ayahs[n]?.size ?: 0)
    }

    val index: AyahIndex by lazy { AyahIndex(ayahs.values.flatten()) }

    fun passage(surah: Int, from: Int, to: Int): List<Ayah> =
        ayahs.getValue(surah).filter { it.ref.ayah in from..to }

    /** Drops a recited basmala before ayah 1 so it is not counted as added words. */
    fun dropLeadingBasmala(surah: Int, from: Int, heard: List<HeardWord>): List<HeardWord> {
        if (from != 1 || surah == 1 || heard.size < BASMALA_KEYS.size) return heard
        val keys = heard.take(BASMALA_KEYS.size).map { ArabicNormalizer.key(it.text) }
        val same = keys.zip(BASMALA_KEYS).count { (a, b) -> a == b }
        return if (same >= BASMALA_KEYS.size - 1) heard.drop(BASMALA_KEYS.size) else heard
    }

    companion object {
        private const val BASMALA = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        private val BASMALA_KEYS = ArabicNormalizer.tokenize(BASMALA).map(ArabicNormalizer::key)

        fun load(context: Context): QuranText {
            val lines = context.assets.open("quran-uthmani.txt").bufferedReader(Charsets.UTF_8).readLines()
            return parse(lines)
        }

        fun parse(lines: List<String>): QuranText {
            val map = sortedMapOf<Int, MutableList<Ayah>>()
            for (line in lines) {
                val parts = line.split('|', limit = 3)
                if (parts.size != 3) continue
                val surah = parts[0].trim().toIntOrNull() ?: continue
                val ayah = parts[1].trim().toIntOrNull() ?: continue
                var text = parts[2].trim()
                if (ayah == 1 && surah != 1 && surah != 9) text = stripBasmala(text)
                map.getOrPut(surah) { mutableListOf() } += Ayah(AyahRef(surah, ayah), text)
            }
            return QuranText(map)
        }

        private fun stripBasmala(text: String): String {
            val words = text.split(' ').filter { it.isNotBlank() }
            val keys = words.take(BASMALA_KEYS.size).map(ArabicNormalizer::key)
            return if (keys == BASMALA_KEYS) words.drop(BASMALA_KEYS.size).joinToString(" ") else text
        }
    }
}
