package org.quranreviewer.matcher

/**
 * Turns Quranic Arabic (Uthmani script, with diacritics and recitation marks) and
 * speech-model output into comparable plain keys.
 *
 * Memorization checks care about which words were said, not about vowel marks or
 * spelling conventions, so the key:
 *  - drops harakat, tanween, shadda, sukun, dagger alef and Quranic annotation marks
 *  - unifies alef/hamza seats, alef maqsura, and ta marbuta
 *  - keeps a word-initial alef (so ما and أم stay different) but drops alef and
 *    standalone hamza inside a word, because Uthmani and standard spelling differ most
 *    in where they write them (مَٰلِكِ vs مالك, ٱلرَّحْمَٰنِ vs الرحمن)
 */
object ArabicNormalizer {

    /** Splits a verse or a transcript into words, dropping tokens that are only marks or numbers. */
    fun tokenize(text: String): List<String> =
        text.split(WHITESPACE)
            .filter { it.isNotBlank() && key(it).isNotEmpty() }

    /** Comparison key for one word. Empty when the token holds no letters. */
    fun key(word: String): String {
        val sb = StringBuilder(word.length)
        for (ch in word) {
            if (isDropped(ch)) continue
            when (ch) {
                'ٱ', 'أ', 'إ', 'آ', 'ا' -> if (sb.isEmpty()) sb.append('ا') // see class comment
                'ء' -> Unit
                'ى', 'ئ', 'ی' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ة' -> sb.append('ه')
                'ک' -> sb.append('ك')
                else -> if (Character.isLetter(ch)) sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun isDropped(ch: Char): Boolean {
        val c = ch.code
        return c in 0x0610..0x061A || // honorific and small marks
            c in 0x064B..0x065F || // harakat, tanween, shadda, sukun
            c == 0x0670 || // dagger alef
            c == 0x0640 || // tatweel
            c in 0x06D6..0x06ED || // Quranic annotation and waqf marks, small waw/ya
            c in 0x0660..0x0669 || // Arabic-Indic digits
            c in 0x06F0..0x06F9 || // Eastern Arabic-Indic digits
            c == 0x06DD || c == 0x06DE || c == 0x06E9 // ayah end, rub el hizb, sajda
    }

    private val WHITESPACE = Regex("\\s+")
}
