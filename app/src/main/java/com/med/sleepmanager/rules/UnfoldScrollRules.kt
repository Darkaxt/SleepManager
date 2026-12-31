package com.med.sleepmanager.rules

/** How a page follows a card that opens or closes, so that the card stays on the screen. */
object UnfoldScrollRules {
    /**
     * The distance to scroll now. [top] and [bottom] are the edges of the card
     * on the screen. What was hidden at the start, [hiddenAbove] and
     * [hiddenBelow], comes into view little by little as [progress] goes from
     * 0 to 1. A card taller than the screen shows its beginning.
     */
    fun step(
        top: Float,
        bottom: Float,
        viewport: Float,
        margin: Float,
        opening: Boolean,
        hiddenAbove: Float,
        hiddenBelow: Float,
        progress: Float
    ): Float {
        if (viewport <= 0f) return 0f
        val left = (1f - progress).coerceIn(0f, 1f)
        // Positive while the page still has to go down.
        val below =
            if (opening) (hiddenBelow(bottom, viewport, margin) - hiddenBelow * left).coerceAtLeast(0f) else 0f
        // How far the page may go down before the top of the card leaves it.
        val room = top - margin + hiddenAbove * left
        return if (room < 0f) room else minOf(below, room)
    }

    fun hiddenAbove(top: Float, margin: Float): Float = (margin - top).coerceAtLeast(0f)

    fun hiddenBelow(bottom: Float, viewport: Float, margin: Float): Float =
        (bottom + margin - viewport).coerceAtLeast(0f)
}
