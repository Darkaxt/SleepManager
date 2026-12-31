package com.med.sleepmanager.diagnostics

import android.content.Context
import android.net.Uri
import android.provider.Settings

/**
 * Lists the vendor settings that can affect sleep or close apps in the
 * background. Each brand uses its own names, so they are matched by keyword
 * and only ever read.
 */
object FirmwareSettingsReport {
    private const val MAX_LINES = 80
    private const val MAX_VALUE_LENGTH = 160

    private val keywords = listOf(
        "clean", "standby", "duraspeed", "whitelist", "white_list",
        "ignored_package", "background", "process_limit", "freeze", "doze",
        "device_idle", "sleep", "suspend", "lid_", "_lid", "hall_", "auto_start",
        "autostart", "auto_launch", "auto_shutdown", "auto_power", "selinux",
        "wifi_off", "bluetooth_off", "separation"
    )

    fun matches(name: String): Boolean {
        val lower = name.lowercase()
        return keywords.any { it in lower }
    }

    fun format(name: String, value: String?): String {
        val flat = value.orEmpty().replace(Regex("\\s+"), " ").trim()
        val shown =
            if (flat.length > MAX_VALUE_LENGTH) flat.take(MAX_VALUE_LENGTH) + "…" else flat
        return "$name = ${shown.ifEmpty { "(empty)" }}"
    }

    fun read(context: Context): List<String> {
        val lines = listOf(
            "system" to Settings.System.CONTENT_URI,
            "global" to Settings.Global.CONTENT_URI,
            "secure" to Settings.Secure.CONTENT_URI
        ).flatMap { (table, uri) ->
            readTable(context, uri)
                ?.filter { (name, _) -> matches(name) }
                ?.sortedBy { (name, _) -> name }
                ?.map { (name, value) -> "$table ${format(name, value)}" }
                ?: listOf("$table: unavailable")
        }
        return if (lines.size <= MAX_LINES) {
            lines
        } else {
            lines.take(MAX_LINES) + "${lines.size - MAX_LINES} more not shown"
        }
    }

    private fun readTable(context: Context, uri: Uri): List<Pair<String, String?>>? =
        runCatching {
            context.contentResolver
                .query(uri, arrayOf("name", "value"), null, null, null)
                ?.use { cursor ->
                    val nameColumn = cursor.getColumnIndexOrThrow("name")
                    val valueColumn = cursor.getColumnIndexOrThrow("value")
                    buildList {
                        while (cursor.moveToNext()) {
                            val name = cursor.getString(nameColumn) ?: continue
                            add(name to cursor.getString(valueColumn))
                        }
                    }
                }
        }.getOrNull()
}
