package org.quranreviewer.app.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.math.sqrt

/** Records 16 kHz mono audio into memory as floats in [-1, 1]. */
class Recorder(private val sampleRate: Int = 16_000, private val maxMinutes: Int = 20) {

    private val _level = MutableStateFlow(0f)
    /** Loudness of the latest chunk, 0 to 1, for the on-screen meter. */
    val level: StateFlow<Float> = _level

    private var buffer = FloatArray(sampleRate * 60)
    private var size = 0

    @Volatile private var stopRequested = false

    /** Records until [stop] is called or the coroutine is cancelled. Returns the audio. */
    @SuppressLint("MissingPermission") // The screen asks for the permission before starting.
    suspend fun record(): FloatArray = withContext(Dispatchers.IO) {
        stopRequested = false
        size = 0
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val chunk = ShortArray(sampleRate / 10) // 100 ms
        val source = MediaRecorder.AudioSource.VOICE_RECOGNITION
        val rec = AudioRecord(source, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, chunk.size * 4))
        check(rec.state == AudioRecord.STATE_INITIALIZED) { "Microphone is not available" }
        val maxSamples = sampleRate * 60 * maxMinutes
        try {
            rec.startRecording()
            while (coroutineContext.isActive && !stopRequested && size < maxSamples) {
                val n = rec.read(chunk, 0, chunk.size)
                if (n <= 0) continue
                ensureCapacity(size + n)
                var sq = 0.0
                for (i in 0 until n) {
                    val v = chunk[i] / 32768f
                    buffer[size + i] = v
                    sq += v * v
                }
                size += n
                _level.value = (sqrt(sq / n) * 4).toFloat().coerceIn(0f, 1f)
            }
        } finally {
            rec.stop()
            rec.release()
            _level.value = 0f
        }
        buffer.copyOf(size)
    }

    fun stop() {
        stopRequested = true
    }

    private fun ensureCapacity(needed: Int) {
        if (needed > buffer.size) buffer = buffer.copyOf(maxOf(needed, buffer.size * 2))
    }
}
