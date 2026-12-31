package com.med.sleepmanager.rules

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextSizeRulesTest {
    @Test
    fun onlyThePocketClassicGetsLargerText() {
        assertTrue(TextSizeRules.needsLargerText("Retroid Pocket Classic"))
        assertTrue(TextSizeRules.needsLargerText("retroid pocketclassic"))
        listOf(
            "Odin3", "AYN Thor", "Retroid Pocket Nova", "Retroid Pocket Duo", "Retroid Pocket 5",
            "RG Rotate", "GT78_VN", ""
        ).forEach { assertFalse(it, TextSizeRules.needsLargerText(it)) }
    }
}
