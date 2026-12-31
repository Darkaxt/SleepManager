package com.med.sleepmanager.device

import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.RequiresApi
import com.med.sleepmanager.rules.FirmwareScriptPage

/**
 * Some ANBERNIC and AYANEO firmwares can run a script the user picks. One
 * script is enough to let SleepManager change Battery Saver for good, without a computer.
 */
internal object BatterySaverSetup {
    const val SCRIPT_NAME = "sleepmanager.sh"

    private const val TAG = "SleepManagerDeviceControl"

    private fun component(page: FirmwareScriptPage): ComponentName =
        when (page) {
            // The firmware really spells its package this way.
            FirmwareScriptPage.RUN_SHELL ->
                ComponentName(
                    "com.anbanic.rgsettings",
                    "com.anbanic.rgsettings.ui.activity.RootShellActivity"
                )
            FirmwareScriptPage.ROOT_SCRIPT ->
                ComponentName(
                    "com.ayaneo.home",
                    "com.ayaneo.settings.ui.global.SettingMainActivity"
                )
        }

    /** The page this firmware offers, null when it has none. */
    fun page(context: Context): FirmwareScriptPage? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return FirmwareScriptPage.entries.firstOrNull { page ->
            runCatching {
                val activity = context.packageManager.getActivityInfo(component(page), 0)
                activity.exported && activity.isEnabled
            }.getOrDefault(false)
        }
    }

    fun pageIntent(page: FirmwareScriptPage): Intent = Intent().setComponent(component(page))

    /** Puts the script in Downloads, where the firmware page can find it. */
    fun saveScript(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            deleteOwnScripts(context)
            val resolver = context.contentResolver
            val file =
                resolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, SCRIPT_NAME)
                        // Keeps Android from adding another extension to the name.
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                ) ?: error("Downloads refused the file")
            resolver.openOutputStream(file)?.use { it.write(script(context.packageName).toByteArray()) }
                ?: error("The file could not be written")
        }.onFailure { Log.e(TAG, "Battery Saver setup file could not be saved", it) }.isSuccess
    }

    fun deleteScript(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        runCatching { deleteOwnScripts(context) }
            .onFailure { Log.w(TAG, "Battery Saver setup file could not be deleted", it) }
    }

    /** The firmware only accepts the command when its output goes through a pipe. */
    internal fun script(packageName: String): String =
        "pm grant $packageName ${BatterySaverSettings.PERMISSION} 2>&1 | cat > /dev/null\n"

    /** Android only lets SleepManager see, and so delete, the files it created itself. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun deleteOwnScripts(context: Context) {
        context.contentResolver.delete(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND " +
                "${MediaStore.MediaColumns.OWNER_PACKAGE_NAME} = ?",
            arrayOf(SCRIPT_NAME, context.packageName)
        )
    }
}
