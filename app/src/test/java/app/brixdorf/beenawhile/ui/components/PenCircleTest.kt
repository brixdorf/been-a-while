// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.components

import androidx.compose.ui.geometry.Rect
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Robolectric, for the Android paths the pen strokes are made of.
@RunWith(AndroidJUnit4::class)
class PenCircleTest {
    @Test
    fun aroundAShortName_widensToAWideEllipse_aboutTheSameMiddle() {
        // "Sai": about as wide as it is tall.
        val area = Rect(100f, 0f, 160f, 60f).wideEnoughForACircle()

        assertEquals(96f, area.width, 0.01f)
        assertEquals(60f, area.height, 0.01f)
        assertEquals(130f, area.center.x, 0.01f)
    }

    @Test
    fun aroundALongName_staysAsItIs() {
        val area = Rect(0f, 0f, 300f, 60f)

        assertEquals(area, area.wideEnoughForACircle())
    }
}
