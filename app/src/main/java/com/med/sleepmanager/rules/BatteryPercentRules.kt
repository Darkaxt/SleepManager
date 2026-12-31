package com.med.sleepmanager.rules

import java.util.Locale
import kotlin.math.abs

/**
 * Battery percentages with one decimal, when the battery gauge measures finely
 * enough. Android itself only gives whole numbers.
 */
object BatteryPercentRules {
    /** Battery used by a sleep: [value] percent, or [lessThan] that. */
    data class Used(val value: String, val lessThan: Boolean)

    /** Android rounds its own number, so a finer one can be this far from it. */
    private const val MAX_LEVEL_GAP = 1.0
    /** The start and the end of a sleep are both rounded. */
    private const val MAX_USED_GAP = 2.0
    private const val SMALLEST = 0.1

    /** Never contradicts [percent], the number in the status bar. */
    fun level(percent: Int, precise: Double?): String =
        if (percent < 100 && precise != null && abs(precise - percent) < MAX_LEVEL_GAP) {
            oneDecimal(precise.coerceAtMost(99.9))
        } else {
            percent.toString()
        }

    /** [precise] is null when the gauge did not measure a decrease. */
    fun used(percent: Int, precise: Double?): Used =
        when {
            precise != null && precise > 0.0 && abs(precise - percent) < MAX_USED_GAP ->
                if (precise < SMALLEST) Used("0.1", true) else Used(oneDecimal(precise), false)
            percent <= 0 -> Used("1", true)
            else -> Used(percent.toString(), false)
        }

    /** A gauge that only counts whole numbers gives exactly that. */
    private fun oneDecimal(value: Double): String =
        String.format(Locale.US, "%.1f", value).removeSuffix(".0")
}
