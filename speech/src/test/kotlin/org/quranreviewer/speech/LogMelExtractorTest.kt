package org.quranreviewer.speech

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Compares against values from an independent numpy + librosa implementation of the
 * NeMo pipeline (see mel_reference.txt).
 */
class LogMelExtractorTest {
    private val reference = javaClass.getResource("/mel_reference.txt")!!.readText().lines().filter { it.isNotBlank() }

    private fun signal() = FloatArray(16_000) { n ->
        (0.3 * sin(2 * PI * 440 * n / 16000) + 0.2 * sin(2 * PI * 1200 * n / 16000 + 0.5) +
            0.05 * sin(2 * PI * 3100 * n / 16000)).toFloat()
    }

    @Test
    fun `mel filterbank matches librosa slaney filters`() {
        val filters = LogMelExtractor().melFilters
        for (line in reference.filter { it.startsWith("filt") }) {
            val (_, m, k, v) = line.split(" ")
            assertEquals(v.toDouble(), filters[m.toInt()][k.toInt()].toDouble(), 1e-6, line)
        }
    }

    @Test
    fun `features match the reference pipeline`() {
        val feats = LogMelExtractor().extract(signal())
        val frames = reference.first { it.startsWith("frames") }.split(" ")[1].toInt()
        assertEquals(80, feats.size)
        assertEquals(frames, feats[0].size)
        for (line in reference.filter { it.startsWith("feat") }) {
            val (_, m, t, v) = line.split(" ")
            val got = feats[m.toInt()][t.toInt()]
            assertTrue(abs(got - v.toDouble()) < 1e-2, "$line, got $got")
        }
    }
}
