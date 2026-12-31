package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnfoldScrollRulesTest {
    /** Plays a card that goes from [from] to [to] and returns the page position at each step. */
    private fun play(
        top: Float,
        from: Float,
        to: Float,
        opening: Boolean,
        closingAbove: Float = 0f
    ): List<Float> {
        val above = UnfoldScrollRules.hiddenAbove(top, MARGIN)
        val below = UnfoldScrollRules.hiddenBelow(top + from, VIEWPORT, MARGIN)
        var scroll = 0f
        return (0..20).map { step ->
            val progress = step / 20f
            val shownTop = top - closingAbove * progress - scroll
            val height = from + (to - from) * progress
            scroll += UnfoldScrollRules.step(
                shownTop, shownTop + height, VIEWPORT, MARGIN, opening, above, below, progress
            )
            scroll
        }
    }

    @Test
    fun `a card that fits does not move the page`() {
        assertTrue(play(top = 100f, from = 60f, to = 300f, opening = true).all { it == 0f })
    }

    @Test
    fun `the page follows a card that opens below the screen`() {
        val scroll = play(top = 700f, from = 60f, to = 400f, opening = true)
        assertEquals(700f + 400f + MARGIN - VIEWPORT, scroll.last(), 0.1f)
        assertTrue(scroll.zipWithNext().all { (a, b) -> b >= a && b - a < 40f })
    }

    @Test
    fun `a card taller than the screen shows its beginning`() {
        val scroll = play(top = 500f, from = 60f, to = 2_000f, opening = true)
        assertEquals(500f - MARGIN, scroll.last(), 0.1f)
    }

    @Test
    fun `what was cut at the bottom comes little by little`() {
        val scroll = play(top = 760f, from = 100f, to = 200f, opening = true)
        assertEquals(0f, scroll.first(), 0.1f)
        assertEquals(760f + 200f + MARGIN - VIEWPORT, scroll.last(), 0.1f)
        assertTrue(scroll.zipWithNext().all { (a, b) -> b - a < 20f })
    }

    @Test
    fun `a card that closes above does not push this one out`() {
        val scroll = play(top = 300f, from = 60f, to = 200f, opening = true, closingAbove = 500f)
        // The card rests against the top of the page.
        assertEquals(300f - 500f - MARGIN, scroll.last(), 0.1f)
    }

    @Test
    fun `closing never moves down and brings a hidden top back`() {
        assertTrue(play(top = 600f, from = 400f, to = 60f, opening = false).all { it == 0f })
        val scroll = play(top = -300f, from = 900f, to = 60f, opening = false)
        assertEquals(0f, scroll.first(), 0.1f)
        assertEquals(-300f - MARGIN, scroll.last(), 0.1f)
    }

    private companion object {
        const val VIEWPORT = 800f
        const val MARGIN = 14f
    }
}
