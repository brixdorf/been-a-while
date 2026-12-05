// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Letters are found with Android's own text rules, so this runs on the oldest Android the app
// supports (13, older Unicode rules) and on a current one.
@Config(sdk = [33, 36])
@RunWith(AndroidJUnit4::class)
class WrapWordsTest {
    // A line fits when it has at most [width] characters (an emoji counts as one).
    private fun wrap(text: String, width: Int) =
        wrapWords(text, maxLines = 2) { it.codePointCount(0, it.length) <= width }

    @Test
    fun shortText_staysOnOneLine() = assertEquals(WrappedText("Mom", cut = false), wrap("Mom", 10))

    @Test
    fun longerText_wrapsBetweenWords() = assertEquals(
        WrappedText("Venkataraghavan\nSubramanian Iyer", cut = false),
        wrap("Venkataraghavan Subramanian Iyer", 16)
    )

    @Test
    fun moreThanTwoLines_endsAfterAWholeWordWithEllipsis() = assertEquals(
        WrappedText("Anna Maria\nLucia…", cut = true),
        wrap("Anna Maria Lucia Rossi", 10)
    )

    @Test
    fun ellipsisThatDoesNotFit_dropsTheLastWordOfTheLine() = assertEquals(
        WrappedText("Anna Maria\nLucia…", cut = true),
        wrap("Anna Maria Lucia Bona Rossi", 10)
    )

    @Test
    fun wordTooLongForTheLine_isCutWithEllipsis_andNothingFollows() = assertEquals(
        WrappedText("Venkata…", cut = true),
        wrap("Venkataraghavan Iyer", 8)
    )

    @Test
    fun wordTooLongOnTheSecondLine_isCutThere() = assertEquals(
        WrappedText("Dr\nVenkata…", cut = true),
        wrap("Dr Venkataraghavan", 8)
    )

    @Test
    fun extraSpaces_areIgnored() =
        assertEquals(WrappedText("Mom Dad", cut = false), wrap("Mom  Dad", 10))

    // Android lets lines break between emoji.
    @Test
    fun emoji_wrapAndAreCutOnlyBetweenWholeEmoji() =
        assertEquals(WrappedText("🌻🌻🌻\n🌻🌻…", cut = true), wrap("🌻🌻🌻🌻🌻🌻🌻", 3))

    // लक्ष्मीप्रिया: ल, then क्ष्मी (क, virama, ष, virama, म, vowel sign), then प्रि, then या.
    @Test
    fun hindiName_isCutBetweenWholeLetters_neverInsideAJoinedLetter() {
        // Not "लक्…", which would split क्ष.
        assertEquals(WrappedText("ल…", cut = true), wrap("लक्ष्मीप्रिया", 4))
        // Not "लक्ष्मीप्र…", which would split the vowel sign ि from र.
        assertEquals(WrappedText("लक्ष्मी…", cut = true), wrap("लक्ष्मीप्रिया", 11))
    }

    // ଲକ୍ଷ୍ମୀପ୍ରିୟା, the same name in Odia, built the same way.
    @Test
    fun odiaName_isCutBetweenWholeLetters_neverInsideAJoinedLetter() {
        // Not "ଲକ୍…", which would split କ୍ଷ.
        assertEquals(WrappedText("ଲ…", cut = true), wrap("ଲକ୍ଷ୍ମୀପ୍ରିୟା", 4))
        // Not "ଲକ୍ଷ୍ମୀପ୍…", which would split ପ୍ର.
        assertEquals(WrappedText("ଲକ୍ଷ୍ମୀ…", cut = true), wrap("ଲକ୍ଷ୍ମୀପ୍ରିୟା", 10))
    }

    @Test
    fun hindiName_wrapsBetweenWords() = assertEquals(
        WrappedText("लक्ष्मी\nप्रिया शर्मा", cut = false),
        wrap("लक्ष्मी प्रिया शर्मा", 13)
    )

    // Android would allow "Ann Mary-" on the first line; a hyphen is never a place to break.
    @Test
    fun hyphenatedName_neverBreaksAtTheHyphen() =
        assertEquals(WrappedText("Ann\nMary-Jane", cut = false), wrap("Ann Mary-Jane", 9))

    @Test
    fun count_neverBreaksAtTheHyphen() =
        assertEquals(WrappedText("12\nreach-outs", cut = false), wrap("12 reach-outs", 10))

    // Chinese has no spaces; Android lets lines break between any two characters.
    @Test
    fun chineseName_wrapsBetweenCharacters() =
        assertEquals(WrappedText("司马相\n如", cut = false), wrap("司马相如", 3))

    @Test
    fun longChineseName_endsWithEllipsisAfterAWholeCharacter() =
        assertEquals(WrappedText("欧阳司\n马相…", cut = true), wrap("欧阳司马相如长卿", 3))

    // Thai has no spaces between words; Android finds them with its dictionary:
    // สมชาย, then ใจดี. Breaking between letters would give "สมชายใ" on the first line.
    @Test
    fun thaiName_wrapsBetweenWords_withoutSpaces() =
        assertEquals(WrappedText("สมชาย\nใจดี", cut = false), wrap("สมชายใจดี", 6))

    // ประเสริฐ and ศักดิ์ are two words with no space between them, then ศรีสุข.
    @Test
    fun longThaiName_endsWithEllipsisAfterAWholeWord() = assertEquals(
        WrappedText("ประเสริฐ\nศักดิ์…", cut = true),
        wrap("ประเสริฐศักดิ์ ศรีสุข", 9)
    )

    // ศักดิ์ is the letters ศั, ก and ดิ์. Not "ศักด…", which would split ด from its marks.
    @Test
    fun thaiWordTooLongForTheLine_isCutBetweenWholeLetters() =
        assertEquals(WrappedText("ศัก…", cut = true), wrap("ศักดิ์", 5))
}
