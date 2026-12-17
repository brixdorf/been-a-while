// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import app.brixdorf.beenawhile.data.contacts.Contact
import java.text.Normalizer
import java.util.Locale

/** The heading for names that don't start with a letter, and for contacts without a name. */
internal const val NO_LETTER = "#"

private val alphabet = ('A'..'Z').map { it.toString() }

/**
 * The letter [contact] is listed under: its address book heading's, else its name's own, as
 * Android has no heading for some scripts. Accents don't count, so É is under E.
 */
internal fun letterOf(contact: Contact): String =
    baseLetter(contact.section) ?: contact.name?.let(::baseLetter) ?: NO_LETTER

/** The letter [text] starts with, as a capital without accents, or null without one. */
private fun baseLetter(text: String): String? {
    val plain = withoutAccents(text.trim()).uppercase(Locale.ROOT)
    if (plain.isEmpty()) return null
    val first = plain.codePointAt(0)
    return if (Character.isLetter(first)) Character.toString(first) else null
}

private val accents = Regex("\\p{Mn}+")

internal fun withoutAccents(text: String): String =
    accents.replace(Normalizer.normalize(text, Normalizer.Form.NFD), "")

/**
 * [letters] in the order they are listed: A to Z, then letters of other scripts as they come,
 * then [NO_LETTER].
 */
internal fun inListOrder(letters: Set<String>): List<String> = alphabet.filter { it in letters } +
    letters.filter { it !in alphabet && it != NO_LETTER } +
    listOf(NO_LETTER).filter { it in letters }

/** A letter on the rail, and where its heading is in the list, or null with nobody under it. */
data class RailLetter(val letter: String, val position: Int?)

/** From how many contacts on the rail shows. */
private const val RAIL_FROM = 30

/**
 * The rail for [items]: all of A to Z and #, and other letters in use, in the list's order.
 * Empty for a list short enough to scroll.
 */
internal fun railLetters(items: List<PickerItem>): List<RailLetter> {
    if (items.count { it is PickerItem.Row } < RAIL_FROM) return emptyList()
    val positions = LinkedHashMap<String, Int>()
    items.forEachIndexed { index, item ->
        if (item is PickerItem.Heading) positions[item.title] = index
    }
    return inListOrder(alphabet.toSet() + positions.keys + NO_LETTER)
        .map { RailLetter(it, positions[it]) }
}
