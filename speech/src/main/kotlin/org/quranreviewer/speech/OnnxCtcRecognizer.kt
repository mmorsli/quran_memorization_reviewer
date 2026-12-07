package org.quranreviewer.speech

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.quranreviewer.matcher.HeardWord
import java.nio.FloatBuffer
import java.nio.LongBuffer

/**
 * Runs a NeMo CTC speech model exported to ONNX (input: features [1, nMels, frames] and
 * their length; output: log-probabilities [1, outFrames, vocab]).
 */
class OnnxCtcRecognizer(
    modelPath: String,
    tokens: TokenTable,
    private val features: LogMelExtractor = LogMelExtractor(),
    private val sampleRate: Int = 16_000,
    /** Duration of one model output frame: 10 ms hop times 8x subsampling. */
    frameMs: Long = 80,
    threads: Int = 4,
) : AutoCloseable {

    private val env = OrtEnvironment.getEnvironment()
    private val session: OrtSession = env.createSession(
        modelPath,
        OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(threads)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        },
    )
    private val decoder = CtcDecoder(tokens, frameMs)
    private val featureInput: String
    private val lengthInput: String?

    init {
        val inputs = session.inputInfo
        featureInput = inputs.keys.firstOrNull { it == "audio_signal" }
            ?: inputs.keys.first { it != "length" }
        lengthInput = inputs.keys.firstOrNull { it != featureInput }
    }

    /** Transcribes 16 kHz mono audio in [-1, 1] into words with times. */
    fun transcribe(samples: FloatArray, onProgress: (Float) -> Unit = {}): List<HeardWord> {
        val segments = AudioSegmenter.split(samples, sampleRate)
        val words = ArrayList<HeardWord>()
        for ((i, seg) in segments.withIndex()) {
            val offsetMs = seg.offsetSamples * 1000L / sampleRate
            words += transcribeSegment(seg.samples, offsetMs)
            onProgress((i + 1).toFloat() / segments.size)
        }
        return words
    }

    private fun transcribeSegment(samples: FloatArray, offsetMs: Long): List<HeardWord> {
        if (samples.size < sampleRate / 10) return emptyList()
        val feats = features.extract(samples)
        val nMels = feats.size
        val frames = feats[0].size
        val flat = FloatArray(nMels * frames)
        for (m in 0 until nMels) System.arraycopy(feats[m], 0, flat, m * frames, frames)

        val featTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(flat), longArrayOf(1, nMels.toLong(), frames.toLong()))
        val lenTensor = lengthInput?.let { OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(frames.toLong())), longArrayOf(1)) }
        try {
            val inputs = buildMap {
                put(featureInput, featTensor)
                if (lengthInput != null && lenTensor != null) put(lengthInput, lenTensor)
            }
            session.run(inputs).use { result ->
                val out = result.get("logprobs").orElse(null) ?: result.get(0)
                @Suppress("UNCHECKED_CAST")
                val logProbs = (out.value as Array<Array<FloatArray>>)[0]
                return decoder.decode(logProbs, offsetMs)
            }
        } finally {
            featTensor.close()
            lenTensor?.close()
        }
    }

    override fun close() {
        session.close()
    }
}
