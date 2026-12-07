package org.quranreviewer.matcher

/** A verse location, such as 1:5 for Al-Fatiha, ayah 5. */
data class AyahRef(val surah: Int, val ayah: Int) {
    override fun toString() = "$surah:$ayah"
}

/** One verse of the expected text, in the app's bundled script. */
data class Ayah(val ref: AyahRef, val text: String) {
    val words: List<String> by lazy { ArabicNormalizer.tokenize(text) }
}

/** One word from the speech model, with optional timing from the audio. */
data class HeardWord(val text: String, val startMs: Long? = null, val endMs: Long? = null)

enum class WordStatus {
    /** Said as written (allowing for accent and spelling differences). */
    CORRECT,

    /** Recognized as the right word but sounding off. Only reported in strict mode. */
    PRONUNCIATION,

    /** A different word was said in its place. */
    WRONG_WORD,

    /** Left out, with recitation continuing after it. */
    SKIPPED,

    /** After the point where the person stopped. Not counted as a mistake. */
    NOT_RECITED,
}

enum class ExtraKind {
    /** A word that is not in the text at this point. */
    ADDED_WORD,

    /** Going back over words just recited, a sign of hesitation. Not counted as a mistake. */
    REPETITION,
}

data class ExpectedWordResult(
    val ayah: AyahRef,
    val indexInAyah: Int,
    val text: String,
    val status: WordStatus,
    val heard: String?,
    val heardStartMs: Long?,
    /** True when a long pause came right before this word. */
    val hesitatedBefore: Boolean,
)

data class ExtraWord(
    val text: String,
    val kind: ExtraKind,
    /** Index into [RecitationReport.words] of the expected word it follows, or -1 at the start. */
    val afterWordIndex: Int,
    val startMs: Long?,
)

enum class AyahStatus { CORRECT, HAS_MISTAKES, SKIPPED, NOT_RECITED }

data class AyahResult(
    val ref: AyahRef,
    val status: AyahStatus,
    val correctWords: Int,
    val totalWords: Int,
)

/** The person drifted into a different, often similar-sounding, ayah. */
data class WrongAyahJump(
    /** The expected ayah where the drift happened. */
    val atAyah: AyahRef,
    /** The ayah the recited words actually come from. */
    val heardFrom: AyahRef,
    val heardWords: List<String>,
)

data class MatchSettings(
    /** Report near-matches as pronunciation mistakes instead of accepting them. */
    val strictPronunciation: Boolean = false,
    /** A silence at least this long before a word is reported as hesitation. */
    val pauseThresholdMs: Long = 3_000,
    /** How many earlier words a repeated word may come from to count as a repetition. */
    val repetitionLookback: Int = 6,
    /** Fewest consecutive unmatched words that are checked for a jump to another ayah. */
    val minJumpWords: Int = 3,
)

data class RecitationReport(
    val words: List<ExpectedWordResult>,
    val extras: List<ExtraWord>,
    val ayahs: List<AyahResult>,
    val jumps: List<WrongAyahJump>,
) {
    /** Expected words up to the point where the person stopped. */
    val recitedWordCount: Int get() = words.count { it.status != WordStatus.NOT_RECITED }
    val correctWordCount: Int get() = words.count { it.status == WordStatus.CORRECT }
    val wrongWordCount: Int get() = words.count { it.status == WordStatus.WRONG_WORD }
    val skippedWordCount: Int get() = words.count { it.status == WordStatus.SKIPPED }
    val pronunciationCount: Int get() = words.count { it.status == WordStatus.PRONUNCIATION }
    val addedWordCount: Int get() = extras.count { it.kind == ExtraKind.ADDED_WORD }
    val repetitionCount: Int get() = extras.count { it.kind == ExtraKind.REPETITION }
    val hesitationCount: Int get() = words.count { it.hesitatedBefore }
    val mistakeCount: Int get() = wrongWordCount + skippedWordCount + pronunciationCount + addedWordCount

    /**
     * Share of recited words said correctly, 0 to 100. Added words count against it, so
     * reciting extra words cannot raise the score.
     */
    val accuracyPercent: Double
        get() {
            val denominator = recitedWordCount + addedWordCount
            return if (denominator == 0) 0.0 else 100.0 * correctWordCount / denominator
        }
}
