package com.med.sleepmanager.rules

/** Where a page stops after the D-pad moved to another element. */
object ControllerScrollRules {
    /** A shorter rest than this is not worth another press. */
    private const val EDGE_SHARE = 0.35f

    /**
     * The scroll position of the edge when the focused element is close to it
     * and stays entirely visible there, or null to scroll only as needed.
     * Element positions are measured from the top of the page content.
     */
    fun edgeTarget(
        direction: Int,
        itemTop: Float,
        itemBottom: Float,
        viewport: Float,
        scroll: Int,
        maxScroll: Int
    ): Int? {
        if (viewport <= 0f || maxScroll <= 0) return null
        val near = viewport * EDGE_SHARE
        return when {
            direction > 0 && scroll < maxScroll -> {
                val needed = maxOf(scroll.toFloat(), itemBottom - viewport)
                maxScroll.takeIf { itemTop >= maxScroll && maxScroll - needed <= near }
            }
            direction < 0 && scroll > 0 -> {
                val needed = minOf(scroll.toFloat(), itemTop).coerceAtLeast(0f)
                0.takeIf { itemBottom <= viewport && needed <= near }
            }
            else -> null
        }
    }
}
