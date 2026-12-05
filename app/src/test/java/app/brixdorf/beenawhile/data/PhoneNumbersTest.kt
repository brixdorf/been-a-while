// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Robolectric, for Android's own PhoneNumberUtils.
@RunWith(AndroidJUnit4::class)
class PhoneNumbersTest {
    private val india = PhoneNumbers("IN")

    @Test
    fun india_withAndWithoutTheCountryCode_isTheSameNumber() {
        assertTrue(india.same("98765 43210", "+91 98765 43210"))
        assertTrue(india.same("+91 98765 43210", "9876543210"))
    }

    @Test
    fun india_withTheTrunkZero_isTheSameNumber() {
        assertTrue(india.same("098765 43210", "+91 98765 43210"))
    }

    @Test
    fun spacesAndDashes_dontMatter() {
        assertTrue(india.same("+91 98765-43210", "+919876543210"))
    }

    @Test
    fun aDifferentNumber_isNotTheSame() {
        assertFalse(india.same("+91 98765 43210", "+91 98765 43211"))
        assertFalse(india.same("98765 43210", "98765 43201"))
    }

    @Test
    fun theSameDigits_inAnotherCountry_areNotTheSame() {
        assertFalse(india.same("98765 43210", "+44 98765 43210"))
    }

    @Test
    fun theUk_withAndWithoutTheCountryCode_isTheSameNumber() {
        assertTrue(PhoneNumbers("GB").same("07700 900001", "+44 7700 900001"))
    }
}
