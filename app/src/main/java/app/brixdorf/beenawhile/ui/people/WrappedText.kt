// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import android.icu.text.BreakIterator
import androidx.compose.ui.text.TextStyle

/** [text] split into lines; [cut] is true when it was shortened and ends with "…". */
data class WrappedText(val text: String, val cut: Boolean)

/**
 * Wraps text into lines and keeps every width and result, per text, font size and width, so
 * rows that scroll back into view don't measure again. [measure] gives a text's width in pixels.
 */
class LineWrapper(private val measure: (String, TextStyle) -> Int) {
    private val widths = HashMap<Pair<String, TextStyle>, Int>()
    private val wrapped = HashMap<Triple<String, TextStyle, Int>, WrappedText>()

    fun width(text: String, style: TextStyle): Int =
        widths.getOrPut(text to style) { measure(text, style) }

    fun wrap(text: String, style: TextStyle, space: Int): WrappedText =
        wrapped.getOrPut(Triple(text, style, space)) {
            wrapWords(text, maxLines = 2) { width(it, style) <= space }
        }
}

/**
 * Wraps [text] into at most [maxLines] lines that each [fits], breaking only where Android's
 * line-break rules allow: at spaces, between Chinese or Japanese characters, between Thai
 * words. Never after a hyphen, so Mary-Jane and reach-outs stay whole. Text that needs more lines ends after a whole piece with "…". A piece too long for a
 * line is cut between whole letters with "…", and nothing after it is shown.
 */
fun wrapWords(text: String, maxLines: Int, fits: (String) -> Boolean): WrappedText {
    val lines = mutableListOf<List<String>>()
    for (piece in linePieces(text.split(' ').filter { it.isNotEmpty() }.joinToString(" "))) {
        val last = lines.lastOrNull()
        when {
            last != null && fits(shown(last + piece)) -> lines[lines.lastIndex] = last + piece

            lines.size < maxLines && fits(piece.trimEnd()) -> lines += listOf(piece)

            else -> {
                if (lines.size < maxLines) lines += listOf(piece)
                val shownLines = lines.dropLast(1).map(::shown) + withEllipsis(lines.last(), fits)
                return WrappedText(shownLines.joinToString("\n"), cut = true)
            }
        }
    }
    return WrappedText(lines.joinToString("\n", transform = ::shown), cut = false)
}

/**
 * [text] in pieces, each ending where Android's line-break rules allow a new line, except
 * after a hyphen.
 */
private fun linePieces(text: String): List<String> {
    val breaks = BreakIterator.getLineInstance().apply { setText(text) }
    return generateSequence(breaks.first()) { breaks.next().takeIf { it != BreakIterator.DONE } }
        .filter { it == 0 || it == text.length || text[it - 1] != '-' }
        .zipWithNext { start, end -> text.substring(start, end) }
        .toList()
}

/** A line as shown: its pieces, without the space at the end. */
private fun shown(pieces: List<String>) = pieces.joinToString("").trimEnd()

/** Ends a line with "…" after its last whole piece that leaves room, or cuts a lone piece short. */
private fun withEllipsis(pieces: List<String>, fits: (String) -> Boolean): String {
    var kept = pieces
    while (kept.size > 1 && !fits(shown(kept) + "…")) kept = kept.dropLast(1)
    val line = shown(kept)
    if (fits("$line…")) return "$line…"
    // Keep as many whole letters as fit, and always at least one.
    val ends = letterEnds(line)
    val end = ends.lastOrNull { fits(line.substring(0, it) + "…") } ?: ends.first()
    return line.substring(0, end) + "…"
}

/** Where [word] can be cut without splitting a letter, by Android's rules (they keep क्ष whole). */
private fun letterEnds(word: String): List<Int> {
    val letters = BreakIterator.getCharacterInstance().apply { setText(word) }
    return generateSequence { letters.next().takeIf { it != BreakIterator.DONE } }.toList()
}
