package org.quranreviewer.matcher

/**
 * Finds which ayah a run of recited words most likely came from. Used to tell a person
 * that they drifted into a similar passage elsewhere (mutashabihat), not just that the
 * words were wrong. Built once from the whole Quran text when the app starts.
 */
class AyahIndex(ayahs: List<Ayah>) {

    private val trigrams: Map<String, List<AyahRef>>

    init {
        val map = HashMap<String, MutableList<AyahRef>>()
        for (ayah in ayahs) {
            val keys = ayah.words.map(ArabicNormalizer::key)
            for (gram in trigramsOf(keys)) {
                val refs = map.getOrPut(gram) { mutableListOf() }
                if (refs.lastOrNull() != ayah.ref) refs.add(ayah.ref)
            }
        }
        trigrams = map
    }

    /**
     * Returns the ayah sharing the most word trigrams with [words], ignoring [exclude].
     * Null when no ayah shares at least one trigram.
     */
    fun bestSource(words: List<String>, exclude: Set<AyahRef> = emptySet()): AyahRef? {
        val keys = words.map(ArabicNormalizer::key)
        val hits = HashMap<AyahRef, Int>()
        for (gram in trigramsOf(keys)) {
            trigrams[gram]?.forEach { ref -> if (ref !in exclude) hits.merge(ref, 1, Int::plus) }
        }
        return hits.maxWithOrNull(compareBy<Map.Entry<AyahRef, Int>> { it.value }
            .thenByDescending { it.key.surah }
            .thenByDescending { it.key.ayah })?.key
    }

    private fun trigramsOf(keys: List<String>): List<String> =
        if (keys.size < 3) emptyList() else (0..keys.size - 3).map { keys.subList(it, it + 3).joinToString(" ") }
}
