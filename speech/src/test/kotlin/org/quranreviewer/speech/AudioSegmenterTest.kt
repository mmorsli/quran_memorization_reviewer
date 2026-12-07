package org.quranreviewer.speech

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AudioSegmenterTest {
    @Test
    fun `short audio stays whole`() {
        assertEquals(1, AudioSegmenter.split(FloatArray(16_000 * 5)).size)
    }

    @Test
    fun `long audio is cut at the quiet gap`() {
        val sr = 16_000
        // 50 s of "speech" with a silent gap from 17.0 s to 17.5 s and from 35 s to 35.5 s
        val x = FloatArray(sr * 50) { i ->
            val s = i.toDouble() / sr
            if (s in 17.0..17.5 || s in 35.0..35.5) 0f else 0.5f
        }
        val segs = AudioSegmenter.split(x, sr)
        assertEquals(3, segs.size)
        val firstCutS = segs[1].offsetSamples.toDouble() / sr
        assertTrue(firstCutS in 17.0..17.5, "cut at $firstCutS")
        assertEquals(x.size, segs.sumOf { it.samples.size })
    }
}
