package com.med.sleepmanager.device

import android.content.Context
import android.provider.Settings

/** MediaTek's background app limiter, found on some AYANEO, KONKR and other handhelds. */
object DuraSpeed {
    enum class State {
        ABSENT,
        OFF,
        ON,

        /** Installed, but the firmware does not say whether it is on. */
        UNKNOWN
    }

    private const val PACKAGE = "com.mediatek.duraspeed"
    private const val KEY = "setting.duraspeed.enabled"

    fun state(context: Context): State {
        val resolver = context.contentResolver
        val value =
            sequenceOf<() -> String?>(
                { Settings.Global.getString(resolver, KEY) },
                { Settings.System.getString(resolver, KEY) },
                { Settings.Secure.getString(resolver, KEY) }
            ).firstNotNullOfOrNull { read -> runCatching(read).getOrNull() }
        return when {
            value == "1" -> State.ON
            value != null -> State.OFF
            runCatching { context.packageManager.getPackageInfo(PACKAGE, 0) }.isSuccess -> State.UNKNOWN
            else -> State.ABSENT
        }
    }
}
