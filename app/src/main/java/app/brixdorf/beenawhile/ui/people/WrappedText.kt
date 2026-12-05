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
 * Wraps [text] between words, never inside one, into at most [maxLines] lines that each [fits].
 * Text that needs more lines ends after a whole word with "…". A word too long for a line
 * is cut short with "…", and nothing after it is shown.
 */
fun wrapWords(text: String, maxLines: Int, fits: (String) -> Boolean): WrappedText {
    val lines = mutableListOf<String>()
    for (word in text.split(' ').filter { it.isNotEmpty() }) {
        val last = lines.lastOrNull()
        when {
            last != null && fits("$last $word") -> lines[lines.lastIndex] = "$last $word"

            lines.size < maxLines && fits(word) -> lines += word

            else -> {
                if (lines.size < maxLines) lines += word
                lines[lines.lastIndex] = withEllipsis(lines.last(), fits)
                return WrappedText(lines.joinToString("\n"), cut = true)
            }
        }
    }
    return WrappedText(lines.joinToString("\n"), cut = false)
}

/** Ends [line] with "…" after its last whole word that leaves room, or cuts a lone word short. */
private fun withEllipsis(line: String, fits: (String) -> Boolean): String {
    var words = line.split(' ')
    while (words.size > 1 && !fits(words.joinToString(" ") + "…")) words = words.dropLast(1)
    val kept = words.joinToString(" ")
    if (fits("$kept…")) return "$kept…"
    // Keep as many whole letters as fit, and always at least one.
    val ends = letterEnds(kept)
    val end = ends.lastOrNull { fits(kept.substring(0, it) + "…") } ?: ends.first()
    return kept.substring(0, end) + "…"
}

/** Where [word] can be cut without splitting a letter, by Android's rules (they keep क्ष whole). */
private fun letterEnds(word: String): List<Int> {
    val letters = BreakIterator.getCharacterInstance().apply { setText(word) }
    return generateSequence { letters.next().takeIf { it != BreakIterator.DONE } }.toList()
}
