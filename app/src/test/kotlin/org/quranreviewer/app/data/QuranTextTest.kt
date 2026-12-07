package org.quranreviewer.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import org.quranreviewer.matcher.HeardWord

class QuranTextTest {
    private val lines = listOf(
        "1|1|بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
        "1|2|ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ",
        "112|1|بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ قُلْ هُوَ ٱللَّهُ أَحَدٌ",
        "112|2|ٱللَّهُ ٱلصَّمَدُ",
        "",
        "# Tanzil license notice",
    )
    private val quran = QuranText.parse(lines)

    @Test
    fun basmalaIsAyahOneOfAlFatihah() {
        assertEquals(4, quran.passage(1, 1, 1).single().words.size)
    }

    @Test
    fun basmalaIsRemovedFromAyahOneOfOtherSurahs() {
        assertEquals("قُلْ هُوَ ٱللَّهُ أَحَدٌ", quran.passage(112, 1, 1).single().text)
    }

    @Test
    fun recitedBasmalaIsIgnoredBeforeAyahOne() {
        val heard = "بسم الله الرحمن الرحيم قل هو الله أحد".split(" ").map { HeardWord(it) }
        assertEquals(listOf("قل", "هو", "الله", "أحد"), quran.dropLeadingBasmala(112, 1, heard).map { it.text })
    }

    @Test
    fun surahListHasAll114WithCounts() {
        assertEquals(114, quran.surahs.size)
        assertEquals(2, quran.surahs[111].ayahCount)
        assertEquals("Al-Ikhlas", quran.surahs[111].nameEn)
    }
}
