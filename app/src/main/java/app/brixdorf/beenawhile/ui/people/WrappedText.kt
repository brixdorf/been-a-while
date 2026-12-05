// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

/** [text] split into lines; [cut] is true when it was shortened and ends with "…". */
data class WrappedText(val text: String, val cut: Boolean)

/** Not written yet: returns [text] as it is. */
fun wrapWords(text: String, maxLines: Int, fits: (String) -> Boolean) = WrappedText(text, cut = false)
