package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ControllerScrollRulesTest {
    private fun target(direction: Int, top: Float, bottom: Float, scroll: Int, max: Int = 500) =
        ControllerScrollRules.edgeTarget(
            direction = direction,
            itemTop = top,
            itemBottom = bottom,
            viewport = 400f,
            scroll = scroll,
            maxScroll = max
        )

    @Test
    fun lastElementShowsTheVeryBottom() {
        // 12 px of margin stay below the last card.
        assertEquals(500, target(direction = 1, top = 780f, bottom = 888f, scroll = 300))
    }

    @Test
    fun firstElementShowsTheVeryTop() {
        assertEquals(0, target(direction = -1, top = 40f, bottom = 160f, scroll = 300))
    }

    @Test
    fun middleOfThePageScrollsOnlyAsNeeded() {
        assertNull(target(direction = 1, top = 500f, bottom = 600f, scroll = 150))
        assertNull(target(direction = -1, top = 300f, bottom = 380f, scroll = 450))
    }

    @Test
    fun neverHidesTheFocusedElement() {
        // Taller than the screen: its top would leave the page.
        assertNull(target(direction = 1, top = 450f, bottom = 880f, scroll = 440))
        assertNull(target(direction = -1, top = 0f, bottom = 460f, scroll = 60))
    }

    @Test
    fun pageThatFitsDoesNotMove() {
        assertNull(target(direction = 1, top = 200f, bottom = 300f, scroll = 0, max = 0))
        assertNull(target(direction = 1, top = 780f, bottom = 888f, scroll = 500))
    }
}
