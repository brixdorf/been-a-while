// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import android.content.Context
import app.brixdorf.beenawhile.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Something the app is made with, and the licence it comes under. */
data class Credit(
    val name: String,
    /** Short, for the list, such as "Apache 2.0". */
    val licence: String,
    val licenceName: String,
    val by: String,
    val text: String
)

/** What AboutLibraries lists while building: every library inside the app. */
@Serializable
class Libraries(val libraries: List<Library>, val licenses: Map<String, LicenceName>)

@Serializable
class Library(
    val uniqueId: String,
    val name: String,
    val organization: Maker? = null,
    val developers: List<Maker> = emptyList(),
    val licenses: List<String> = emptyList()
)

@Serializable
class Maker(val name: String? = null)

@Serializable
class LicenceName(val name: String)

private val json = Json { ignoreUnknownKeys = true }

fun readLibraries(context: Context): Libraries = json.decodeFromString(
    context.resources.openRawResource(R.raw.aboutlibraries).bufferedReader().use { it.readText() }
)

// Copied into the library by DataStore, so its own text is used (see ownCredits).
private const val PROTOBUF = "androidx.datastore:datastore-preferences-external-protobuf"

// The MIT licence names who holds the copyright, so its own text is used too.
private const val APTABASE = "com.github.aptabase:aptabase-kotlin"

/** One product is many libraries: these share a row, by the start of their ID. */
private val families = listOf(
    "androidx.compose" to "Jetpack Compose",
    "androidx.datastore:" to "DataStore",
    "androidx.lifecycle:" to "Lifecycle",
    "androidx.navigation3:" to "Navigation 3",
    "androidx.room3:" to "Room",
    "androidx.sqlite:" to "SQLite",
    "androidx." to "AndroidX",
    "org.jetbrains.kotlin:" to "Kotlin",
    "org.jetbrains.kotlinx:kotlinx-coroutines" to "Kotlin Coroutines",
    "org.jetbrains.kotlinx:kotlinx-serialization" to "Kotlin Serialization",
    "com.squareup.okio:" to "Okio"
)

/**
 * A row for each product and licence, with the licence's text from [text]. A library of no known
 * family gets its own row.
 */
fun Libraries.toCredits(text: (licence: String) -> String): List<Credit> = libraries
    .filter { it.uniqueId != PROTOBUF && it.uniqueId != APTABASE }
    .flatMap { library ->
        val family = families.firstOrNull { library.uniqueId.startsWith(it.first) }?.second
        library.licenses.map { licence ->
            val apache = licence == "Apache-2.0"
            Credit(
                name = family ?: library.name,
                // The name in the list is whatever the library calls it.
                licence = if (apache) "Apache 2.0" else licence,
                licenceName = if (apache) "Apache License 2.0" else licenses.getValue(licence).name,
                by = (library.organization?.name ?: library.developers.firstOrNull()?.name)
                    .orEmpty(),
                text = text(licence)
            )
        }
    }
    .distinctBy { it.name to it.licence }
    .sortedBy { it.name.lowercase() }

/** The app's own licence. */
fun appLicence(context: Context) = Credit(
    context.getString(R.string.app_name),
    "GPL 3.0",
    "GNU General Public License 3.0",
    "Romit Raj Sahu",
    context.licenceFile("GPL-3.0")
)

/** With a text of their own: the icons, pictures, fonts, Aptabase and the copied Protobuf. */
private fun ownCredits(context: Context): List<Credit> {
    fun font(name: String, by: String) =
        Credit(name, "OFL 1.1", "SIL Open Font License 1.1", by, context.licenceFile("$name-OFL"))
    return listOf(
        Credit(
            "Aptabase",
            "MIT",
            "MIT License",
            "Sumbit Labs Ltd.",
            context.licenceFile("Aptabase-MIT")
        ),
        Credit(
            "Protocol Buffers",
            "BSD 3-Clause",
            "BSD 3-Clause License",
            "Google",
            context.licenceFile("Protobuf-BSD-3-Clause")
        ),
        Credit(
            "Tabler Icons",
            "MIT",
            "MIT License",
            "Paweł Kuna",
            context.licenceFile("Tabler-Icons-MIT")
        ),
        Credit(
            "Humaaans",
            "CC0",
            "CC0 1.0 Universal",
            "Pablo Stanley",
            context.licenceFile("CC0-1.0")
        ),
        font("Quicksand", "Andrew Paglinawan"),
        font("Figtree", "Erik Kennedy"),
        font("Caveat", "Impallari Type")
    )
}

/** From the project's `licences` folder, which goes into the app as it is. */
private fun Context.licenceFile(name: String) =
    assets.open("$name.txt").bufferedReader().use { it.readText() }

fun allCredits(context: Context): List<Credit> =
    readLibraries(context).toCredits(context::licenceFile) + ownCredits(context)

/** A paragraph of a licence, without the line breaks that fitted it to 80 columns. */
data class Paragraph(val text: String, val heading: Boolean)

fun licenceParagraphs(text: String): List<Paragraph> {
    val paragraphs = mutableListOf<Paragraph>()
    val current = mutableListOf<String>()
    fun end() {
        if (current.isNotEmpty()) paragraphs += Paragraph(current.joinToString(" "), false)
        current.clear()
    }
    text.lines().map { it.trim() }.forEach { line ->
        when {
            // Blank, or a line of dashes.
            line.none { it.isLetterOrDigit() } -> end()

            // A short line in capitals on its own, not the middle of a shouted paragraph.
            current.isEmpty() && line.length <= 60 && line.any { it.isLetter() } &&
                line.none { it.isLowerCase() } -> paragraphs += Paragraph(line, true)

            else -> current += line
        }
    }
    end()
    return paragraphs
}
