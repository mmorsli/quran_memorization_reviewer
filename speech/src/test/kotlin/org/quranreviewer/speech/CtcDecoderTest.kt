package org.quranreviewer.speech

import kotlin.test.Test
import kotlin.test.assertEquals

class CtcDecoderTest {
    private val tokens = TokenTable.parse(
        """
        <unk> 0
        ▁الحمد 1
        ▁لل 2
        ه 3
        ▁رب 4
        <blk> 5
        """.trimIndent(),
    )

    /** One frame per entry: the class that wins that frame. */
    private fun frames(vararg best: Int) = Array(best.size) { t ->
        FloatArray(6) { v -> if (v == best[t]) 0f else -10f }
    }

    @Test
    fun `blank is read from tokens file`() {
        assertEquals(5, tokens.blankId)
    }

    @Test
    fun `repeats merge, blanks split, pieces join into words with times`() {
        val words = CtcDecoder(tokens, frameMs = 80).decode(frames(5, 1, 1, 5, 2, 3, 5, 5, 4, 4, 5), offsetMs = 1000)
        assertEquals(listOf("الحمد", "لله", "رب"), words.map { it.text })
        assertEquals(1000L + 80, words[0].startMs)
        assertEquals(1000L + 4 * 80, words[1].startMs)
        assertEquals(1000L + 6 * 80, words[1].endMs)
    }

    @Test
    fun `blank defaults to last id when tokens file has none`() {
        assertEquals(2, TokenTable.parse("▁a 0\n▁b 1").blankId)
    }
}
