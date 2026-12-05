// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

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
    var kept = words.joinToString(" ")
    while (kept.codePointCount(0, kept.length) > 1 && !fits("$kept…")) {
        kept = kept.substring(0, kept.offsetByCodePoints(kept.length, -1))
    }
    return "$kept…"
}
