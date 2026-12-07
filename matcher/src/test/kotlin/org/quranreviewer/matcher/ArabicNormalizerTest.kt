package org.quranreviewer.matcher

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ArabicNormalizerTest {
    private fun key(w: String) = ArabicNormalizer.key(w)

    @Test
    fun `uthmani and standard spellings give the same key`() {
        assertEquals(key("مالك"), key("مَٰلِكِ"))
        assertEquals(key("الرحمن"), key("ٱلرَّحْمَٰنِ"))
        assertEquals(key("العالمين"), key("ٱلْعَٰلَمِينَ"))
        assertEquals(key("الضالين"), key("ٱلضَّآلِّينَ"))
        assertEquals(key("الذي"), key("ٱلَّذِى"))
        assertEquals(key("إياك"), key("اياك"))
    }

    @Test
    fun `short words that differ in meaning stay different`() {
        assertNotEquals(key("ما"), key("أم"))
        assertNotEquals(key("من"), key("ما"))
    }

    @Test
    fun `waqf marks and ayah numbers are not words`() {
        assertEquals(listOf("ذَٰلِكَ", "ٱلْكِتَٰبُ"), ArabicNormalizer.tokenize("ذَٰلِكَ ٱلْكِتَٰبُ ۛ ١"))
    }
}
