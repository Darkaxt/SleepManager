package com.med.sleepmanager.device

import com.med.sleepmanager.rules.GamePauseRules

/** An app whose audio players SleepManager paused, with what is needed to restart them. */
data class PausedGame(
    val packageName: String,
    val uid: Int,
    val playerIds: List<Int>
) {
    fun encode(): String = "$packageName|$uid|${playerIds.joinToString(",")}"

    companion object {
        /** Null when the stored value is damaged; it is never run as a command. */
        fun decode(value: String): PausedGame? {
            val parts = value.split('|')
            if (parts.size != 3 || !GamePauseRules.isSafePackageName(parts[0])) return null
            val uid = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return null
            val ids = parts[2].split(',').map { it.toIntOrNull() ?: return null }
            return PausedGame(parts[0], uid, ids)
        }
    }
}

enum class GameResumeResult { RESUMED, CLOSED_DURING_SLEEP, FAILED }

/**
 * Pauses and restarts the audio of one app through a privileged shell.
 *
 * The app itself keeps running. Freezing its process was tried first and
 * removed: Android closes a frozen app that does not answer broadcasts, and
 * an audio stream frozen while it plays can stay silent for good.
 */
class GameAudio(
    private val apkPath: String,
    private val execute: (String) -> Result<String?>
) {
    /** Players that are playing now; [fixed] of them cannot be paused. */
    data class Players(val ids: List<Int>, val fixed: Int)

    fun focusedPackages(): List<String> =
        GamePauseRules.focusedPackages(
            run("dumpsys window | grep -o 'mFocusedApp=[^}]*' | tr '\\n' ' '")
        )

    /** Null when the system did not answer. */
    fun playing(uid: Int): Players? = tool("list $uid")

    fun pause(game: PausedGame): Boolean =
        tool("pause ${game.uid} ${game.playerIds.joinToString(",")}")?.ids?.isNotEmpty() == true

    /** Players the app stopped or closed by itself are left alone. */
    fun resume(game: PausedGame): GameResumeResult {
        tool("start ${game.uid} ${game.playerIds.joinToString(",")}")
            ?: return GameResumeResult.FAILED
        val process = execute("pidof -s ${game.packageName}")
        return when {
            process.isFailure -> GameResumeResult.FAILED
            process.getOrNull()?.trim()?.toIntOrNull() != null -> GameResumeResult.RESUMED
            else -> GameResumeResult.CLOSED_DURING_SLEEP
        }
    }

    /** True while any app keeps an audio output open, which blocks deep sleep. */
    fun audioKeepsDeviceAwake(): Boolean? =
        run("dumpsys power | grep -c \"PARTIAL_WAKE_LOCK.*'AudioMix'\"")
            ?.toIntOrNull()
            ?.let { it > 0 }

    private fun tool(arguments: String): Players? {
        if (!APK_PATH.matches(apkPath)) return null
        val name = GameAudioTool::class.java.name
        return parseReply(run("CLASSPATH=$apkPath app_process /system/bin $name $arguments"))
    }

    private fun run(command: String): String? =
        execute(command).getOrNull()?.trim()?.ifEmpty { null }

    companion object {
        private val APK_PATH = Regex("/[A-Za-z0-9_./=~-]+\\.apk")
        private val REPLY = Regex("OK \\[([0-9,]*)] (\\d+)")

        internal fun formatReply(ids: List<Int>, fixed: Int): String =
            "OK [${ids.joinToString(",")}] $fixed"

        internal fun parseReply(output: String?): Players? {
            val match = REPLY.find(output.orEmpty()) ?: return null
            val ids = match.groupValues[1].split(',').mapNotNull(String::toIntOrNull)
            return Players(ids, match.groupValues[2].toInt())
        }
    }
}
