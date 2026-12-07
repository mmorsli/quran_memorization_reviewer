package org.quranreviewer.speech

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Audio features in the form NVIDIA NeMo's FastConformer models expect
 * (AudioToMelSpectrogramPreprocessor defaults): pre-emphasis, a centered STFT with a
 * symmetric Hann window, power spectrum, Slaney mel filterbank, natural log with a small
 * guard, then per-feature normalization over time.
 */
class LogMelExtractor(private val config: FeatureConfig = FeatureConfig()) {

    private val window: FloatArray = FloatArray(config.nFft).also { w ->
        val offset = (config.nFft - config.winLength) / 2
        val n = config.winLength
        for (i in 0 until n) w[offset + i] = (0.5 - 0.5 * cos(2.0 * PI * i / (n - 1))).toFloat()
    }

    /** Mel filterbank, [nMels][nFft / 2 + 1]. */
    val melFilters: Array<FloatArray> = slaneyMelFilters(config)

    /** Number of feature frames produced for [sampleCount] samples. */
    fun frameCount(sampleCount: Int): Int = sampleCount / config.hopLength + 1

    /** Returns features as [nMels][frames]. */
    fun extract(samples: FloatArray): Array<FloatArray> {
        val x = preEmphasize(samples)
        val pad = config.nFft / 2
        val frames = frameCount(x.size)
        val bins = config.nFft / 2 + 1
        val out = Array(config.nMels) { FloatArray(frames) }
        val re = DoubleArray(config.nFft)
        val im = DoubleArray(config.nFft)
        val power = DoubleArray(bins)

        for (t in 0 until frames) {
            val start = t * config.hopLength - pad
            for (i in 0 until config.nFft) {
                val idx = start + i
                re[i] = if (idx in x.indices) (x[idx] * window[i]).toDouble() else 0.0
                im[i] = 0.0
            }
            Fft.transform(re, im)
            for (k in 0 until bins) power[k] = re[k] * re[k] + im[k] * im[k]
            for (m in 0 until config.nMels) {
                val f = melFilters[m]
                var s = 0.0
                for (k in 0 until bins) s += f[k] * power[k]
                out[m][t] = ln(s + config.logGuard).toFloat()
            }
        }
        if (config.normalizePerFeature) normalize(out)
        return out
    }

    private fun preEmphasize(samples: FloatArray): FloatArray {
        val c = config.preEmphasis
        if (c == 0f || samples.isEmpty()) return samples
        val y = FloatArray(samples.size)
        y[0] = samples[0]
        for (i in 1 until samples.size) y[i] = samples[i] - c * samples[i - 1]
        return y
    }

    private fun normalize(feats: Array<FloatArray>) {
        for (row in feats) {
            val n = row.size
            if (n == 0) continue
            var mean = 0.0
            for (v in row) mean += v
            mean /= n
            var sq = 0.0
            for (v in row) sq += (v - mean) * (v - mean)
            val std = (if (n > 1) sqrt(sq / (n - 1)) else 0.0) + 1e-5
            for (i in row.indices) row[i] = ((row[i] - mean) / std).toFloat()
        }
    }

    companion object {
        private const val F_SP = 200.0 / 3
        private const val MIN_LOG_HZ = 1000.0
        private const val MIN_LOG_MEL = MIN_LOG_HZ / F_SP
        private val LOG_STEP = ln(6.4) / 27.0

        fun hzToMel(hz: Double): Double =
            if (hz < MIN_LOG_HZ) hz / F_SP else MIN_LOG_MEL + ln(hz / MIN_LOG_HZ) / LOG_STEP

        fun melToHz(mel: Double): Double =
            if (mel < MIN_LOG_MEL) mel * F_SP else MIN_LOG_HZ * exp(LOG_STEP * (mel - MIN_LOG_MEL))

        /** Same as librosa.filters.mel(norm="slaney", htk=False). */
        fun slaneyMelFilters(c: FeatureConfig): Array<FloatArray> {
            val bins = c.nFft / 2 + 1
            val fftFreqs = DoubleArray(bins) { it * (c.sampleRate / 2.0) / (bins - 1) }
            val minMel = hzToMel(c.fMin)
            val maxMel = hzToMel(c.fMax ?: c.sampleRate / 2.0)
            val melF = DoubleArray(c.nMels + 2) { melToHz(minMel + (maxMel - minMel) * it / (c.nMels + 1)) }
            return Array(c.nMels) { i ->
                val lowerW = melF[i + 1] - melF[i]
                val upperW = melF[i + 2] - melF[i + 1]
                val enorm = 2.0 / (melF[i + 2] - melF[i])
                FloatArray(bins) { k ->
                    val lower = (fftFreqs[k] - melF[i]) / lowerW
                    val upper = (melF[i + 2] - fftFreqs[k]) / upperW
                    (max(0.0, min(lower, upper)) * enorm).toFloat()
                }
            }
        }
    }
}

data class FeatureConfig(
    val sampleRate: Int = 16_000,
    val nFft: Int = 512,
    val winLength: Int = 400,
    val hopLength: Int = 160,
    val nMels: Int = 80,
    val preEmphasis: Float = 0.97f,
    val logGuard: Double = 5.960464477539063e-8, // 2^-24
    val normalizePerFeature: Boolean = true,
    val fMin: Double = 0.0,
    val fMax: Double? = null,
)

/** In-place iterative radix-2 complex FFT. Size must be a power of two. */
internal object Fft {
    fun transform(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        require(n == im.size && n and (n - 1) == 0) { "FFT size must be a power of two" }
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) {
                var t = re[i]; re[i] = re[j]; re[j] = t
                t = im[i]; im[i] = im[j]; im[j] = t
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wRe = cos(ang)
            val wIm = kotlin.math.sin(ang)
            var i = 0
            while (i < n) {
                var curRe = 1.0
                var curIm = 0.0
                for (k in 0 until len / 2) {
                    val aRe = re[i + k]; val aIm = im[i + k]
                    val bRe = re[i + k + len / 2] * curRe - im[i + k + len / 2] * curIm
                    val bIm = re[i + k + len / 2] * curIm + im[i + k + len / 2] * curRe
                    re[i + k] = aRe + bRe; im[i + k] = aIm + bIm
                    re[i + k + len / 2] = aRe - bRe; im[i + k + len / 2] = aIm - bIm
                    val nRe = curRe * wRe - curIm * wIm
                    curIm = curRe * wIm + curIm * wRe
                    curRe = nRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}
