package com.med.sleepmanager.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log

/** Battery Saver through Android's own settings, once SleepManager has the permission for it. */
internal class BatterySaverSettings(
    private val read: (key: String) -> String?,
    private val write: (key: String, value: String?) -> Boolean,
    /** Null when Android does not say. */
    private val isPowerSaveMode: () -> Boolean?,
    private val now: () -> Long = SystemClock::elapsedRealtime,
    private val sleep: (Long) -> Unit = SystemClock::sleep
) : BatterySaverRoute {
    constructor(context: Context) : this(
        read = { key -> Settings.Global.getString(context.contentResolver, key) },
        write = { key, value -> Settings.Global.putString(context.contentResolver, key, value) },
        isPowerSaveMode = { context.getSystemService(PowerManager::class.java)?.isPowerSaveMode }
    )

    /** Android applies the setting a moment later, so the real state is what counts. */
    override fun setEnabled(enabled: Boolean): Boolean {
        if (!put(BatterySaverRoute.LOW_POWER, if (enabled) "1" else "0")) return false
        if (reaches(enabled)) return true

        Log.w(TAG, "Battery Saver setting was not applied enabled=$enabled")
        // A refused request must not take effect later, once the device is awake.
        if (enabled) put(BatterySaverRoute.LOW_POWER, "0")
        return false
    }

    override fun writeSetting(key: String, value: String?): Boolean = put(key, value)

    override fun readSetting(key: String): Result<String?> =
        runCatching { read(key)?.trim()?.takeUnless { it.isEmpty() || it == "null" } }

    private fun reaches(enabled: Boolean): Boolean {
        val deadline = now() + CONFIRM_TIMEOUT_MS
        while (isPowerSaveMode() != enabled) {
            if (now() >= deadline) return false
            sleep(CONFIRM_STEP_MS)
        }
        return true
    }

    private fun put(key: String, value: String?): Boolean =
        runCatching { write(key, value) }
            .onFailure { Log.e(TAG, "Setting $key could not be written", it) }
            .getOrDefault(false)

    companion object {
        const val PERMISSION = Manifest.permission.WRITE_SECURE_SETTINGS

        private const val TAG = "SleepManagerDeviceControl"
        private const val CONFIRM_TIMEOUT_MS = 1_500L
        private const val CONFIRM_STEP_MS = 20L

        fun permissionGranted(context: Context): Boolean =
            context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED
    }
}
