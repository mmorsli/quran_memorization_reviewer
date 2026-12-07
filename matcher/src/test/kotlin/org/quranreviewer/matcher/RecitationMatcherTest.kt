package org.quranreviewer.matcher

import org.quranreviewer.matcher.TestText.fatiha
import org.quranreviewer.matcher.TestText.heard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecitationMatcherTest {
    private val matcher = RecitationMatcher()

    private val fatihaPlain = "بسم الله الرحمن الرحيم الحمد لله رب العالمين الرحمن الرحيم مالك يوم الدين " +
        "إياك نعبد وإياك نستعين اهدنا الصراط المستقيم صراط الذين أنعمت عليهم غير المغضوب عليهم ولا الضالين"

    @Test
    fun `perfect recitation in standard spelling scores 100`() {
        val r = matcher.match(fatiha, heard(fatihaPlain))
        assertEquals(29, r.words.size)
        assertEquals(100.0, r.accuracyPercent)
        assertTrue(r.ayahs.all { it.status == AyahStatus.CORRECT })
    }

    @Test
    fun `perfect recitation in uthmani script scores 100`() {
        val r = matcher.match(fatiha, heard(fatiha.joinToString(" ") { it.text }))
        assertEquals(100.0, r.accuracyPercent)
    }

    @Test
    fun `accent blurring one letter of a long word is accepted`() {
        // ض said like د, a common substitution for non-native speakers
        val r = matcher.match(fatiha.subList(6, 7), heard("صراط الذين أنعمت عليهم غير المغدوب عليهم ولا الضالين"))
        assertEquals(100.0, r.accuracyPercent)
    }

    @Test
    fun `strict mode reports the same blur as pronunciation`() {
        val strict = RecitationMatcher(MatchSettings(strictPronunciation = true))
        val r = strict.match(fatiha.subList(6, 7), heard("صراط الذين أنعمت عليهم غير المغدوب عليهم ولا الضالين"))
        assertEquals(1, r.pronunciationCount)
        assertEquals("ٱلْمَغْضُوبِ", r.words.single { it.status == WordStatus.PRONUNCIATION }.text)
    }

    @Test
    fun `wrong word is reported with what was heard`() {
        val r = matcher.match(fatiha.subList(4, 5), heard("إياك نعبد وإياك نستغفر"))
        val wrong = r.words.single { it.status == WordStatus.WRONG_WORD }
        assertEquals("نَسْتَعِينُ", wrong.text)
        assertEquals("نستغفر", wrong.heard)
        assertEquals(75.0, r.accuracyPercent)
    }

    @Test
    fun `skipped word is reported`() {
        val r = matcher.match(fatiha.subList(1, 2), heard("الحمد لله العالمين"))
        assertEquals(listOf("رَبِّ"), r.words.filter { it.status == WordStatus.SKIPPED }.map { it.text })
    }

    @Test
    fun `skipped ayah is reported at ayah level`() {
        val withoutAyah3 = "بسم الله الرحمن الرحيم الحمد لله رب العالمين مالك يوم الدين"
        val r = matcher.match(fatiha.subList(0, 4), heard(withoutAyah3))
        assertEquals(AyahStatus.SKIPPED, r.ayahs[2].status)
        assertEquals(listOf(AyahStatus.CORRECT, AyahStatus.CORRECT, AyahStatus.SKIPPED, AyahStatus.CORRECT), r.ayahs.map { it.status })
    }

    @Test
    fun `added word lowers the score`() {
        val r = matcher.match(fatiha.subList(3, 4), heard("مالك يوم القيامة الدين"))
        assertEquals(1, r.addedWordCount)
        assertEquals(75.0, r.accuracyPercent)
    }

    @Test
    fun `going back over words is a repetition, not a mistake`() {
        val r = matcher.match(fatiha.subList(1, 2), heard("الحمد لله الحمد لله رب العالمين"))
        assertEquals(2, r.repetitionCount)
        assertEquals(0, r.mistakeCount)
        assertEquals(100.0, r.accuracyPercent)
    }

    @Test
    fun `stopping early is not counted as skipping`() {
        val r = matcher.match(fatiha, heard("بسم الله الرحمن الرحيم الحمد لله رب العالمين"))
        assertEquals(8, r.recitedWordCount)
        assertEquals(100.0, r.accuracyPercent)
        assertEquals(AyahStatus.NOT_RECITED, r.ayahs.last().status)
        assertEquals(0, r.skippedWordCount)
    }

    @Test
    fun `long pause before a word is marked as hesitation`() {
        val words = listOf(
            HeardWord("مالك", 0, 500),
            HeardWord("يوم", 600, 900),
            HeardWord("الدين", 5_000, 5_600),
        )
        val r = matcher.match(fatiha.subList(3, 4), words)
        assertEquals(listOf(false, false, true), r.words.map { it.hesitatedBefore })
        assertEquals(100.0, r.accuracyPercent)
    }

    @Test
    fun `empty recitation scores zero without crashing`() {
        val r = matcher.match(fatiha, emptyList())
        assertEquals(0.0, r.accuracyPercent)
        assertTrue(r.words.all { it.status == WordStatus.NOT_RECITED })
    }
}
