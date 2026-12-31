package com.med.sleepmanager.rules

/** Chooses the text sizes of the app for the screen of the device. */
object TextSizeRules {
    /**
     * The Retroid Pocket Classic has a sharp but small screen: Android's usual
     * sizes come out smaller there than on the other handhelds.
     */
    fun needsLargerText(model: String): Boolean =
        model.replace(" ", "").contains("retroidpocketclassic", ignoreCase = true)
}
