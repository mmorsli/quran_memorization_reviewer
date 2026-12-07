package org.quranreviewer.speech

import kotlin.math.sqrt

/**
 * Splits a long recording into pieces short enough for the model, cutting at the
 * quietest point near each limit so words are not split in half.
 */
object AudioSegmenter {

    data class Segment(val offsetSamples: Int, val samples: FloatArray)

    fun split(
        samples: FloatArray,
        sampleRate: Int = 16_000,
        maxSeconds: Double = 20.0,
        searchSeconds: Double = 5.0,
    ): List<Segment> {
        val maxLen = (maxSeconds * sampleRate).toInt()
        if (samples.size <= maxLen) return listOf(Segment(0, samples))
        val frame = sampleRate * 30 / 1000 // 30 ms energy frames
        val segments = ArrayList<Segment>()
        var start = 0
        while (start < samples.size) {
            val remaining = samples.size - start
            if (remaining <= maxLen) {
                segments += Segment(start, samples.copyOfRange(start, samples.size))
                break
            }
            val searchFrom = start + maxLen - (searchSeconds * sampleRate).toInt()
            var bestCut = start + maxLen
            var bestEnergy = Double.MAX_VALUE
            var pos = searchFrom
            while (pos + frame <= start + maxLen) {
                val e = rms(samples, pos, frame)
                if (e < bestEnergy) { bestEnergy = e; bestCut = pos + frame / 2 }
                pos += frame
            }
            segments += Segment(start, samples.copyOfRange(start, bestCut))
            start = bestCut
        }
        return segments
    }

    private fun rms(x: FloatArray, from: Int, len: Int): Double {
        var s = 0.0
        for (i in from until from + len) s += x[i] * x[i]
        return sqrt(s / len)
    }
}
