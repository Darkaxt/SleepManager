package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class AxisLabelRulesTest {
    private fun stride(centers: List<Float>, width: Float) =
        AxisLabelRules.stride(centers, centers.map { width }, gap = 8f, min = 0f, max = 300f)

    @Test
    fun allLabelsWhenThereIsRoom() {
        assertEquals(1, stride(listOf(60f, 120f, 180f, 240f), 40f))
    }

    @Test
    fun everySecondLabelWhenTheyWouldTouch() {
        assertEquals(2, stride(listOf(60f, 120f, 180f, 240f), 60f))
    }

    @Test
    fun aLabelPushedInFromTheEdgeStillCounts() {
        assertEquals(2, stride(listOf(4f, 56f, 160f), 50f))
    }

    @Test
    fun noLabels() {
        assertEquals(1, stride(emptyList(), 50f))
    }
}
