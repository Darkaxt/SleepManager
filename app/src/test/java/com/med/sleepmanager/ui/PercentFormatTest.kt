package com.med.sleepmanager.ui

import com.med.sleepmanager.ui.screens.formatDrainRate
import com.med.sleepmanager.ui.screens.formatPercentTwoDecimals
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class PercentFormatTest {
    @Test fun numbersLookTheSameInEveryLanguage() {
        val language = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            assertEquals("0.23", formatPercentTwoDecimals(0.234))
            assertEquals("0.23", formatDrainRate(0.234))
        } finally {
            Locale.setDefault(language)
        }
    }
}
