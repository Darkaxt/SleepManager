package com.med.sleepmanager.rules

/** The app in front, as Android's window manager describes it. */
data class FrontWindow(
    val packageName: String,
    /** True when the app asked Android to hide the status bar. */
    val statusBarHidden: Boolean
)

/** Decides when the status bar left over an app after wake may be cleared. */
object FullScreenRules {
    private val STATUS_BAR =
        Regex("type=(?:statusBars|ITYPE_STATUS_BAR) frame=\\S+ visible=(true|false)")

    /**
     * Only the Odin 3 is known to have this problem. Android already reports
     * the bar as hidden while it is still drawn, so it cannot be detected.
     */
    fun isAffectedModel(model: String): Boolean =
        model.replace(" ", "").contains("odin3", ignoreCase = true)

    /** Null when the output of `dumpsys window displays` has no usable answer. */
    fun frontWindow(output: String?): FrontWindow? {
        val packageName = GamePauseRules.focusedPackages(output).firstOrNull() ?: return null
        val statusBar = STATUS_BAR.find(output.orEmpty()) ?: return null
        return FrontWindow(packageName, statusBarHidden = statusBar.groupValues[1] == "false")
    }

    fun shouldRestore(front: FrontWindow, ownPackage: String): Boolean =
        front.statusBarHidden && front.packageName != ownPackage
}
