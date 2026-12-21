package com.med.sleepmanager.protection

import android.hardware.display.DisplayManager
import android.view.Display

/**
 * External-display detection used as the dock signal for clamshell handling
 * and behavior history. Name-based: not every USB dock exposes a display.
 */
internal class ExternalDisplays(private val displayManager: DisplayManager?) {
    fun hasConnected(): Boolean =
        displayManager
            ?.displays
            ?.any(::isExternal) == true

    fun hasActive(): Boolean =
        displayManager
            ?.displays
            ?.any { display ->
                isExternal(display) &&
                    display.state == Display.STATE_ON
            } == true

    companion object {
        fun isExternal(display: Display): Boolean {
            if (display.displayId == Display.DEFAULT_DISPLAY) return false
            val name = display.name.lowercase()
            return name.contains("dp screen") ||
                name.contains("hdmi") ||
                name.contains("external")
        }
    }
}
