package com.med.sleepmanager.rules

/** What SleepManager knows about an app that is open when the device sleeps. */
data class OpenAppTraits(
    val packageName: String,
    val isSystemApp: Boolean,
    val isHomeApp: Boolean,
    /** `ApplicationInfo.category`; -1 when the app does not declare one. */
    val category: Int
)

/** Decides which open app may be paused during sleep. */
object GamePauseRules {
    private const val CATEGORY_GAME = 0
    private const val CATEGORY_AUDIO = 1
    private const val CATEGORY_VIDEO = 2
    private const val CATEGORY_MAPS = 6

    private val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")
    private val FOCUSED_APP = Regex("mFocusedApp=ActivityRecord\\{\\S+ u\\d+ ([^/\\s]+)/")

    /**
     * Packages from `dumpsys window` mFocusedApp entries. Dual-screen devices
     * report one per display.
     */
    fun focusedPackages(output: String?): List<String> =
        FOCUSED_APP.findAll(output.orEmpty())
            .map { it.groupValues[1] }
            .filter(::isSafePackageName)
            .distinct()
            .toList()

    /** Package names go into privileged commands, so accept nothing else. */
    fun isSafePackageName(value: String): Boolean = PACKAGE_NAME.matches(value)

    /**
     * Emulators rarely declare themselves as games, so any regular app is
     * accepted, except apps that must keep running or belong to the system.
     */
    fun canPause(app: OpenAppTraits, neverPause: Set<String>): Boolean =
        isSafePackageName(app.packageName) &&
            app.packageName !in neverPause &&
            !app.isHomeApp &&
            app.category !in setOf(CATEGORY_AUDIO, CATEGORY_VIDEO, CATEGORY_MAPS) &&
            (!app.isSystemApp || app.category == CATEGORY_GAME)

    /** The home screen and system apps always keep running: saying so tells nothing. */
    fun worthReportingWhenLeftRunning(app: OpenAppTraits): Boolean =
        !app.isHomeApp && !app.isSystemApp
}
