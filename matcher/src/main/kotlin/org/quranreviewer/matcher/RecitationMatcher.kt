package org.quranreviewer.matcher

/**
 * Compares what a person recited against the passage they chose and labels every word.
 *
 * The speech model's output is aligned to the expected words with a weighted edit
 * distance (Needleman-Wunsch). Because the expected text is known, an accent that blurs
 * a letter only shifts a word from an exact to a near match; it is not marked wrong.
 */
class RecitationMatcher(
    private val settings: MatchSettings = MatchSettings(),
    private val index: AyahIndex? = null,
) {

    private enum class Op { MATCH, NEAR, SUB, DEL, INS }

    private class Expected(val ayah: AyahRef, val indexInAyah: Int, val text: String, val key: String)

    fun match(passage: List<Ayah>, heard: List<HeardWord>): RecitationReport {
        val expected = passage.flatMap { ayah ->
            ayah.words.mapIndexed { i, w -> Expected(ayah.ref, i, w, ArabicNormalizer.key(w)) }
        }
        val spoken = heard.filter { ArabicNormalizer.key(it.text).isNotEmpty() }
        val spokenKeys = spoken.map { ArabicNormalizer.key(it.text) }

        val ops = align(expected.map { it.key }, spokenKeys)

        val words = ArrayList<ExpectedWordResult>(expected.size)
        val extras = ArrayList<ExtraWord>()
        // For each op, the expected and heard index it consumed (or -1).
        val opExpected = IntArray(ops.size)
        val opHeard = IntArray(ops.size)
        var e = 0
        var h = 0
        var lastHeardEndMs: Long? = null
        for ((k, op) in ops.withIndex()) {
            opExpected[k] = if (op == Op.INS) -1 else e
            opHeard[k] = if (op == Op.DEL) -1 else h
            when (op) {
                Op.MATCH, Op.NEAR, Op.SUB -> {
                    val hw = spoken[h]
                    val status = when (op) {
                        Op.MATCH -> WordStatus.CORRECT
                        Op.NEAR -> if (settings.strictPronunciation) WordStatus.PRONUNCIATION else WordStatus.CORRECT
                        else -> WordStatus.WRONG_WORD
                    }
                    val paused = hw.startMs != null && lastHeardEndMs != null &&
                        hw.startMs - lastHeardEndMs >= settings.pauseThresholdMs
                    val ex = expected[e]
                    words += ExpectedWordResult(ex.ayah, ex.indexInAyah, ex.text, status, hw.text, hw.startMs, paused)
                    lastHeardEndMs = hw.endMs ?: hw.startMs ?: lastHeardEndMs
                    e++; h++
                }
                Op.DEL -> {
                    val ex = expected[e]
                    words += ExpectedWordResult(ex.ayah, ex.indexInAyah, ex.text, WordStatus.SKIPPED, null, null, false)
                    e++
                }
                Op.INS -> {
                    val hw = spoken[h]
                    val kind = if (isRepetition(spokenKeys[h], words.size, expected)) ExtraKind.REPETITION else ExtraKind.ADDED_WORD
                    extras += ExtraWord(hw.text, kind, words.size - 1, hw.startMs)
                    lastHeardEndMs = hw.endMs ?: hw.startMs ?: lastHeardEndMs
                    h++
                }
            }
        }

        markNotRecitedTail(words)
        val jumps = findJumps(ops, opExpected, opHeard, expected, spoken, passage)
        return RecitationReport(words, extras, summarizeAyahs(passage, words), jumps)
    }

    /** A heard word repeats one of the last few expected words already passed. */
    private fun isRepetition(heardKey: String, position: Int, expected: List<Expected>): Boolean {
        val from = maxOf(0, position - settings.repetitionLookback)
        for (i in from until position) {
            if (WordSimilarity.closeness(expected[i].key, heardKey) != Closeness.DIFFERENT) return true
        }
        return false
    }

    /** Words after the last one the person reached are not mistakes: they just stopped there. */
    private fun markNotRecitedTail(words: MutableList<ExpectedWordResult>) {
        val lastReached = words.indexOfLast { it.status != WordStatus.SKIPPED }
        for (i in lastReached + 1 until words.size) {
            words[i] = words[i].copy(status = WordStatus.NOT_RECITED)
        }
    }

    private fun summarizeAyahs(passage: List<Ayah>, words: List<ExpectedWordResult>): List<AyahResult> {
        val byAyah = words.groupBy { it.ayah }
        return passage.map { ayah ->
            val ws = byAyah[ayah.ref].orEmpty()
            val correct = ws.count { it.status == WordStatus.CORRECT }
            val status = when {
                ws.isNotEmpty() && ws.all { it.status == WordStatus.NOT_RECITED } -> AyahStatus.NOT_RECITED
                ws.isNotEmpty() && ws.all { it.status == WordStatus.SKIPPED } -> AyahStatus.SKIPPED
                correct == ws.size -> AyahStatus.CORRECT
                else -> AyahStatus.HAS_MISTAKES
            }
            AyahResult(ayah.ref, status, correct, ws.size)
        }
    }

    /**
     * Looks at runs of heard words that did not match the expected text. When a run is
     * long enough and matches another ayah, the person most likely jumped there.
     */
    private fun findJumps(
        ops: List<Op>,
        opExpected: IntArray,
        opHeard: IntArray,
        expected: List<Expected>,
        spoken: List<HeardWord>,
        passage: List<Ayah>,
    ): List<WrongAyahJump> {
        val idx = index ?: return emptyList()
        val passageRefs = passage.map { it.ref }.toSet()
        val jumps = ArrayList<WrongAyahJump>()
        var k = 0
        while (k < ops.size) {
            if (ops[k] != Op.SUB && ops[k] != Op.INS && ops[k] != Op.DEL) { k++; continue }
            val start = k
            while (k < ops.size && (ops[k] == Op.SUB || ops[k] == Op.INS || ops[k] == Op.DEL)) k++
            val heardRun = (start until k).mapNotNull { j -> opHeard[j].takeIf { it >= 0 }?.let { spoken[it].text } }
            if (heardRun.size < settings.minJumpWords) continue
            val source = idx.bestSource(heardRun, exclude = passageRefs) ?: continue
            val atExpected = (start until k).firstNotNullOfOrNull { j -> opExpected[j].takeIf { it >= 0 } }
                ?: (start - 1 downTo 0).firstNotNullOfOrNull { j -> opExpected[j].takeIf { it >= 0 } }
                ?: continue
            jumps += WrongAyahJump(expected[atExpected].ayah, source, heardRun)
        }
        return jumps
    }

    private fun align(exp: List<String>, heard: List<String>): List<Op> {
        val n = exp.size
        val m = heard.size
        val cost = Array(n + 1) { DoubleArray(m + 1) }
        val back = Array(n + 1) { arrayOfNulls<Op>(m + 1) }
        for (i in 1..n) { cost[i][0] = i * GAP; back[i][0] = Op.DEL }
        for (j in 1..m) { cost[0][j] = j * GAP; back[0][j] = Op.INS }
        for (i in 1..n) {
            for (j in 1..m) {
                val closeness = WordSimilarity.closeness(exp[i - 1], heard[j - 1])
                val (diagOp, diagCost) = when (closeness) {
                    Closeness.EXACT -> Op.MATCH to 0.0
                    Closeness.NEAR -> Op.NEAR to NEAR_COST
                    Closeness.DIFFERENT -> Op.SUB to SUB_COST
                }
                var best = cost[i - 1][j - 1] + diagCost
                var bestOp = diagOp
                val del = cost[i - 1][j] + GAP
                if (del < best) { best = del; bestOp = Op.DEL }
                val ins = cost[i][j - 1] + GAP
                // On a tie, place extra words as late as possible, right after the words they repeat.
                if (ins <= best) { best = ins; bestOp = Op.INS }
                cost[i][j] = best
                back[i][j] = bestOp
            }
        }
        val ops = ArrayList<Op>(n + m)
        var i = n
        var j = m
        while (i > 0 || j > 0) {
            val op = back[i][j]!!
            ops += op
            when (op) {
                Op.DEL -> i--
                Op.INS -> j--
                else -> { i--; j-- }
            }
        }
        ops.reverse()
        return ops
    }

    private companion object {
        const val GAP = 1.0
        const val NEAR_COST = 0.4
        const val SUB_COST = 1.5
    }
}
