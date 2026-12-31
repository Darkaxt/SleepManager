package com.med.sleepmanager.integration

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.util.Log
import com.med.sleepmanager.rules.SlotStatus
import com.med.sleepmanager.rules.SlotWork
import org.json.JSONObject

/** [processes] belong to the versions of slot. that are busy, and die with them. */
class SlotAnswer(val status: SlotStatus, val processes: List<IBinder>)

/**
 * Asks slot. whether it still needs the network. Read-only: nothing here
 * controls slot.
 */
object SlotController {
    private const val TAG = "SlotController"
    private const val METHOD_STATUS = "status"
    private const val EXTRA_STATUS = "status"
    private const val EXTRA_ALIVE = "alive"
    private const val API_VERSION = 1

    private val PACKAGES = listOf("fyi.slot.konkr", "fyi.slot.konkr.beta")

    /** With the build made to test slot., which is never asked. */
    val ALL_PACKAGES = PACKAGES.toSet() + "fyi.slot.konkr.diag"

    private fun authority(packageName: String) = "$packageName.sleep"

    private fun uri(packageName: String): Uri = Uri.parse("content://${authority(packageName)}")

    /** The versions of slot. that can say whether they are busy. */
    private fun providers(context: Context): List<String> =
        PACKAGES.filter { packageName ->
            runCatching {
                @Suppress("DEPRECATION")
                context.packageManager
                    .resolveContentProvider(authority(packageName), 0)
                    ?.packageName == packageName
            }.getOrDefault(false)
        }

    fun available(context: Context): Boolean = providers(context).isNotEmpty()

    fun open(context: Context): Boolean {
        val intent = providers(context)
            .firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
            ?: return false
        return runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    /** Blocks while slot. answers. Null when no version of slot. gave a usable answer. */
    fun ask(context: Context): SlotAnswer? {
        val answers = providers(context).mapNotNull { packageName ->
            runCatching {
                // Unstable: Android would close SleepManager too if slot. stopped while answering.
                val answer = context.contentResolver
                    .acquireUnstableContentProviderClient(authority(packageName))
                    ?.use { it.call(METHOD_STATUS, null, null) }
                parseStatus(answer?.getString(EXTRA_STATUS))?.let { status ->
                    SlotAnswer(
                        status,
                        listOfNotNull(answer?.getBinder(EXTRA_ALIVE)).filter { status.busy }
                    )
                }
            }.onFailure { Log.w(TAG, "status call failed", it) }.getOrNull()
        }
        if (answers.isEmpty()) return null
        return SlotAnswer(
            SlotStatus(answers.flatMap { it.status.work }.toSet()),
            answers.flatMap { it.processes }
        )
    }

    fun registerObserver(context: Context, handler: Handler, onChanged: () -> Unit): ContentObserver {
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) = onChanged()
        }
        providers(context).forEach { packageName ->
            runCatching {
                context.contentResolver.registerContentObserver(uri(packageName), false, observer)
            }.onFailure { Log.w(TAG, "status changes cannot be observed", it) }
        }
        return observer
    }

    internal fun parseStatus(raw: String?): SlotStatus? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val json = JSONObject(raw)
            if (json.optInt("apiVersion", -1) != API_VERSION) return null
            if (!json.getBoolean("busy")) return SlotStatus(emptySet())
            val work = json.optJSONArray("work")
            val kinds = (0 until (work?.length() ?: 0))
                .map { SlotWork.of(work!!.optString(it)) }
                .toSet()
            SlotStatus(kinds.ifEmpty { setOf(SlotWork.OTHER) })
        }.getOrNull()
    }
}
