package org.quranreviewer.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.quranreviewer.matcher.AyahRef
import org.quranreviewer.matcher.AyahResult
import org.quranreviewer.matcher.AyahStatus
import org.quranreviewer.matcher.ExpectedWordResult
import org.quranreviewer.matcher.ExtraKind
import org.quranreviewer.matcher.ExtraWord
import org.quranreviewer.matcher.RecitationReport
import org.quranreviewer.matcher.WordStatus
import org.quranreviewer.matcher.WrongAyahJump
import java.io.File

/** One recitation and its full report. */
data class Session(
    val id: Long,
    val surah: Int,
    val fromAyah: Int,
    val toAyah: Int,
    val durationMs: Long,
    val report: RecitationReport,
)

/** Saves sessions as one JSON file each in the app's private storage. */
class SessionStore(context: Context) {
    private val dir = File(context.filesDir, "sessions").apply { mkdirs() }

    fun save(session: Session) {
        File(dir, "${session.id}.json").writeText(toJson(session).toString())
    }

    fun load(id: Long): Session? =
        File(dir, "$id.json").takeIf { it.exists() }?.let { runCatching { fromJson(JSONObject(it.readText())) }.getOrNull() }

    /** Newest first. */
    fun all(): List<Session> =
        dir.listFiles { f -> f.extension == "json" }.orEmpty()
            .mapNotNull { runCatching { fromJson(JSONObject(it.readText())) }.getOrNull() }
            .sortedByDescending { it.id }

    private fun ref(o: JSONObject) = AyahRef(o.getInt("s"), o.getInt("a"))
    private fun JSONObject.putRef(key: String, r: AyahRef) = put(key, JSONObject().put("s", r.surah).put("a", r.ayah))
    private fun JSONObject.optLongOrNull(key: String) = if (has(key) && !isNull(key)) getLong(key) else null
    private fun JSONObject.optStringOrNull(key: String) = if (has(key) && !isNull(key)) getString(key) else null

    private fun toJson(s: Session): JSONObject {
        val r = s.report
        return JSONObject()
            .put("id", s.id).put("surah", s.surah).put("from", s.fromAyah).put("to", s.toAyah).put("duration", s.durationMs)
            .put("words", JSONArray(r.words.map { w ->
                JSONObject().putRef("ref", w.ayah).put("i", w.indexInAyah).put("t", w.text).put("st", w.status.name)
                    .put("h", w.heard).put("ms", w.heardStartMs).put("hes", w.hesitatedBefore)
            }))
            .put("extras", JSONArray(r.extras.map { e ->
                JSONObject().put("t", e.text).put("k", e.kind.name).put("after", e.afterWordIndex).put("ms", e.startMs)
            }))
            .put("ayahs", JSONArray(r.ayahs.map { a ->
                JSONObject().putRef("ref", a.ref).put("st", a.status.name).put("c", a.correctWords).put("n", a.totalWords)
            }))
            .put("jumps", JSONArray(r.jumps.map { j ->
                JSONObject().putRef("at", j.atAyah).putRef("from", j.heardFrom).put("w", JSONArray(j.heardWords))
            }))
    }

    private fun fromJson(o: JSONObject): Session {
        fun arr(key: String) = o.getJSONArray(key).let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
        val report = RecitationReport(
            words = arr("words").map { w ->
                ExpectedWordResult(
                    ref(w.getJSONObject("ref")), w.getInt("i"), w.getString("t"), WordStatus.valueOf(w.getString("st")),
                    w.optStringOrNull("h"), w.optLongOrNull("ms"), w.getBoolean("hes"),
                )
            },
            extras = arr("extras").map { e ->
                ExtraWord(e.getString("t"), ExtraKind.valueOf(e.getString("k")), e.getInt("after"), e.optLongOrNull("ms"))
            },
            ayahs = arr("ayahs").map { a ->
                AyahResult(ref(a.getJSONObject("ref")), AyahStatus.valueOf(a.getString("st")), a.getInt("c"), a.getInt("n"))
            },
            jumps = arr("jumps").map { j ->
                val w = j.getJSONArray("w")
                WrongAyahJump(ref(j.getJSONObject("at")), ref(j.getJSONObject("from")), (0 until w.length()).map { w.getString(it) })
            },
        )
        return Session(o.getLong("id"), o.getInt("surah"), o.getInt("from"), o.getInt("to"), o.getLong("duration"), report)
    }
}
