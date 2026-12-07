package org.quranreviewer.speech

import org.quranreviewer.matcher.HeardWord

/** Model vocabulary, read from a sherpa-onnx style tokens.txt ("piece id" per line). */
class TokenTable(private val pieces: Array<String>, val blankId: Int) {
    val size: Int get() = pieces.size
    operator fun get(id: Int): String = pieces.getOrElse(id) { "" }

    companion object {
        const val WORD_START = '▁'

        fun parse(text: String): TokenTable {
            val entries = text.lineSequence()
                .map { it.trimEnd() }
                .filter { it.isNotEmpty() }
                .map { line ->
                    val cut = line.lastIndexOf(' ')
                    require(cut > 0) { "Bad tokens line: $line" }
                    line.substring(0, cut) to line.substring(cut + 1).toInt()
                }
                .toList()
            val size = entries.maxOf { it.second } + 1
            val pieces = Array(size) { "" }
            for ((piece, id) in entries) pieces[id] = piece
            val blank = entries.firstOrNull { it.first == "<blk>" || it.first == "<blank>" }?.second ?: size
            return TokenTable(pieces, blank)
        }
    }
}

/**
 * Greedy CTC decoding: best class per frame, merge repeats, drop blanks. SentencePiece
 * pieces that start with ▁ begin a new word. Word times come from the frames where
 * their pieces were emitted.
 */
class CtcDecoder(private val tokens: TokenTable, private val frameMs: Long) {

    fun decode(logProbs: Array<FloatArray>, offsetMs: Long = 0): List<HeardWord> {
        val words = ArrayList<HeardWord>()
        val current = StringBuilder()
        var wordStart = -1
        var wordEnd = -1
        var prev = -1

        fun flush() {
            val text = current.toString().trim()
            if (text.isNotEmpty() && wordStart >= 0) {
                words += HeardWord(text, offsetMs + wordStart * frameMs, offsetMs + (wordEnd + 1) * frameMs)
            }
            current.clear()
            wordStart = -1
        }

        for ((t, row) in logProbs.withIndex()) {
            var best = 0
            for (v in 1 until row.size) if (row[v] > row[best]) best = v
            if (best != prev && best != tokens.blankId && best < tokens.size) {
                val piece = tokens[best]
                if (!piece.startsWith("<")) {
                    if (piece.startsWith(TokenTable.WORD_START)) {
                        flush()
                        current.append(piece.substring(1))
                    } else {
                        current.append(piece)
                    }
                    if (wordStart < 0) wordStart = t
                    wordEnd = t
                }
            }
            prev = best
        }
        flush()
        return words
    }
}
