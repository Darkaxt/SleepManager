package com.med.sleepmanager.rules

/** Keeps the labels under a chart readable on a narrow screen. */
object AxisLabelRules {
    /**
     * Shows every label, or every second one, and so on, until none touches
     * the next. [centers] are in drawing order; labels never leave [min]..[max].
     */
    fun stride(
        centers: List<Float>,
        widths: List<Float>,
        gap: Float,
        min: Float,
        max: Float
    ): Int {
        for (stride in 1..centers.size) {
            var previousEnd = Float.NEGATIVE_INFINITY
            val fits =
                centers.indices.step(stride).all { index ->
                    val width = widths[index]
                    val start = start(centers[index], width, min, max)
                    val free = start >= previousEnd + gap
                    previousEnd = start + width
                    free
                }
            if (fits) return stride
        }
        return 1
    }

    fun start(center: Float, width: Float, min: Float, max: Float): Float =
        (center - width / 2).coerceIn(min, (max - width).coerceAtLeast(min))
}
