package org.quranreviewer.matcher

/** How closely a heard word matches an expected word, after normalization. */
enum class Closeness { EXACT, NEAR, DIFFERENT }

internal object WordSimilarity {

    /**
     * Short words get no tolerance, because one letter changes the word entirely
     * (من and ما). Longer words tolerate one or two letter differences, which covers
     * accents that blur similar letters and spelling differences between scripts.
     */
    fun closeness(expectedKey: String, heardKey: String): Closeness {
        if (expectedKey == heardKey) return Closeness.EXACT
        if (expectedKey.isEmpty() || heardKey.isEmpty()) return Closeness.DIFFERENT
        val allowed = when (maxOf(expectedKey.length, heardKey.length)) {
            in 0..3 -> 0
            in 4..6 -> 1
            else -> 2
        }
        return if (levenshtein(expectedKey, heardKey) <= allowed) Closeness.NEAR else Closeness.DIFFERENT
    }

    fun levenshtein(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[b.length]
    }
}
