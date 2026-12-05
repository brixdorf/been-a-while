// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import android.icu.lang.UCharacter
import android.icu.text.BreakIterator

/** [text] split into lines; [cut] is true when it was shortened and ends with "…". */
data class WrappedText(val text: String, val cut: Boolean)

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

/**
 * Where [word] can be cut without splitting a letter, as Android groups letters, but never
 * right after a virama (as in क्ष), which joins the letters around it. Android 13's rules
 * still allow a cut there; newer Unicode rules don't.
 */
private fun letterEnds(word: String): List<Int> {
    val letters = BreakIterator.getCharacterInstance().apply { setText(word) }
    return generateSequence { letters.next().takeIf { it != BreakIterator.DONE } }
        .filter { it == word.length || !endsWithVirama(word.substring(0, it)) }
        .toList()
}

private fun endsWithVirama(text: String): Boolean {
    val trimmed = text.trimEnd('\u200D')
    if (trimmed.isEmpty()) return false
    val last = trimmed.codePointBefore(trimmed.length)
    return UCharacter.getCombiningClass(last) == VIRAMA_COMBINING_CLASS
}

private const val VIRAMA_COMBINING_CLASS = 9
