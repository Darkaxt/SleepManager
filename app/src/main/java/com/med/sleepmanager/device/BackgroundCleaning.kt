package com.med.sleepmanager.device

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.med.sleepmanager.rules.BackgroundCleaningRules

/**
 * "Clean process when standby" on AYN and similar firmware: some time after
 * the screen turns off, the system force-stops running apps that are not on
 * its ignore list. AYN's Game Assistant has a second list for its own cleaner.
 */
object BackgroundCleaning {
    private const val TAG = "SleepManager"
    private const val KEY_ENABLED = "auto_clean_processes"
    private const val KEY_CLOSES_OPEN_APP = "allow_clean_foreground_process"
    private const val KEY_IGNORED = "auto_clean_ignored_packages"
    private const val KEY_ASSISTANT_KEEP = "app_whiteList"
    private const val GAME_ASSISTANT = "com.odin.gameassistant"

    data class State(
        val enabled: Boolean,
        /** The user asked the firmware to close the open app as well. */
        val closesOpenApp: Boolean,
        val selfProtected: Boolean,
        /** False when nothing on this device closes apps by itself right now. */
        val canCloseApps: Boolean
    )

    /** Null when the firmware has no such cleaner. */
    fun state(context: Context): State? {
        val enabled = read(context, KEY_ENABLED)
        val assistant = hasGameAssistant(context)
        if (enabled == null && !assistant) return null
        val self = context.packageName
        return State(
            enabled = enabled == "1",
            closesOpenApp = read(context, KEY_CLOSES_OPEN_APP) == "1",
            selfProtected =
                self in BackgroundCleaningRules.parse(read(context, KEY_IGNORED)) &&
                    (!assistant || self in BackgroundCleaningRules.parse(read(context, KEY_ASSISTANT_KEEP))),
            // The assistant cleans on its own, whatever the system setting says.
            canCloseApps = enabled == "1" || assistant
        )
    }

    /** Puts SleepManager on every list the firmware uses. */
    fun protectSelf(context: Context): Boolean {
        val self = listOf(context.packageName)
        val ignored = add(KEY_IGNORED, self) != null
        val assistant = !hasGameAssistant(context) || add(KEY_ASSISTANT_KEEP, self) != null
        return ignored && assistant
    }

    /** Adds [packages] to the ignore list; returns those that were not on it, null on failure. */
    fun ignore(packages: List<String>): List<String>? = add(KEY_IGNORED, packages)

    fun stopIgnoring(packages: Collection<String>): Boolean {
        val current = readPrivileged(KEY_IGNORED) ?: return false
        return write(KEY_IGNORED, current - packages.toSet())
    }

    private fun add(key: String, packages: List<String>): List<String>? {
        val current = readPrivileged(key) ?: return null
        val missing = packages.filter { it !in current }.distinct()
        if (missing.isEmpty()) return emptyList()
        return missing.takeIf { write(key, current + missing) }
    }

    private fun hasGameAssistant(context: Context): Boolean =
        runCatching { context.packageManager.getPackageInfo(GAME_ASSISTANT, 0) }.isSuccess

    private fun read(context: Context, key: String): String? =
        runCatching { Settings.System.getString(context.contentResolver, key) }.getOrNull()?.trim()

    private fun readPrivileged(key: String): List<String>? =
        DeviceControlController.executePrivileged("settings get system $key")
            .map(BackgroundCleaningRules::parse)
            .getOrNull()

    private fun write(key: String, packages: List<String>): Boolean {
        val value = BackgroundCleaningRules.format(packages)
        if (value == null) {
            Log.w(TAG, "Background cleaning list has unexpected content, left unchanged: $key")
            return false
        }
        val command =
            if (value.isEmpty()) "settings delete system $key" else "settings put system $key $value"
        return DeviceControlController.executePrivileged(command).isSuccess &&
            readPrivileged(key) == packages
    }
}
