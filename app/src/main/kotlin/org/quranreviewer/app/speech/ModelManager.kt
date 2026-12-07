package org.quranreviewer.app.speech

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.quranreviewer.app.BuildConfig
import org.quranreviewer.speech.OnnxCtcRecognizer
import org.quranreviewer.speech.TokenTable
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads the speech model once into private storage and loads it. Recognition then
 * runs fully offline.
 */
class ModelManager(context: Context) {
    private val dir = File(context.filesDir, "model").apply { mkdirs() }
    private val modelFile = File(dir, MODEL)
    private val tokensFile = File(dir, TOKENS)
    private val licenseFile = File(dir, LICENSE)

    @Volatile private var recognizer: OnnxCtcRecognizer? = null

    val isReady: Boolean get() = modelFile.exists() && tokensFile.exists()

    /** Downloads any missing file, reporting progress from 0 to 1. */
    suspend fun download(onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val files = listOf(TOKENS to tokensFile, LICENSE to licenseFile, MODEL to modelFile)
        for ((i, pair) in files.withIndex()) {
            val (name, target) = pair
            if (target.exists()) continue
            fetch("${BuildConfig.MODEL_BASE_URL}/$name", target) { p -> onProgress((i + p) / files.size) }
        }
        onProgress(1f)
    }

    /** Loads the model on first use. Call from a background thread. */
    fun recognizer(): OnnxCtcRecognizer {
        recognizer?.let { return it }
        synchronized(this) {
            recognizer?.let { return it }
            val tokens = TokenTable.parse(tokensFile.readText())
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
            return OnnxCtcRecognizer(modelFile.absolutePath, tokens, threads = threads).also { recognizer = it }
        }
    }

    private fun fetch(url: String, target: File, onProgress: (Float) -> Unit) {
        val part = File(target.path + ".part")
        var conn = URL(url).openConnection() as HttpURLConnection
        // GitHub release downloads redirect to another host.
        var redirects = 0
        while (true) {
            conn.instanceFollowRedirects = true
            if (part.exists()) conn.setRequestProperty("Range", "bytes=${part.length()}-")
            conn.connectTimeout = 20_000
            conn.readTimeout = 30_000
            val code = conn.responseCode
            if (code in 300..399 && redirects < 5) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                conn = URL(URL(url), next).openConnection() as HttpURLConnection
                redirects++
                continue
            }
            if (code != 200 && code != 206) throw IllegalStateException("HTTP $code for $url")
            break
        }
        val resumed = conn.responseCode == 206
        if (!resumed) part.delete()
        val already = if (resumed) part.length() else 0L
        val total = conn.contentLengthLong.let { if (it > 0) it + already else -1L }
        conn.inputStream.use { input ->
            java.io.FileOutputStream(part, resumed).use { out ->
                val buf = ByteArray(64 * 1024)
                var done = already
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    if (total > 0) onProgress(done.toFloat() / total)
                }
            }
        }
        conn.disconnect()
        check(part.renameTo(target)) { "Could not save $target" }
    }

    companion object {
        const val MODEL = "model.int8.onnx"
        const val TOKENS = "tokens.txt"
        const val LICENSE = "MODEL_LICENSE.txt"
        /** Approximate download size shown to the user. */
        const val APPROX_SIZE_MB = 120
    }
}
