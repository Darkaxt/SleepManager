package com.med.sleepmanager.device

import android.annotation.SuppressLint
import android.media.AudioPlaybackConfiguration
import android.os.IBinder
import kotlin.system.exitProcess

/**
 * Small command line program, started with `app_process` by the privileged
 * shell. It uses Android's own player controls, which need a permission that
 * regular apps cannot get.
 *
 * `list <uid>` prints the audio players of an app that are playing.
 * `pause <uid> <ids>` and `start <uid> <ids>` control them.
 *
 * It always prints one line, read by [GameAudio].
 */
@SuppressLint("PrivateApi", "DiscouragedPrivateApi", "SoonBlockedPrivateApi", "BlockedPrivateApi")
object GameAudioTool {
    private const val STATE_STARTED = 2
    private const val STATE_PAUSED = 3

    /** AAudio registers its players, but ignores pause requests. */
    private const val TYPE_AAUDIO = 13

    @JvmStatic
    fun main(args: Array<String>) {
        val line =
            runCatching { run(args[0], args[1].toInt(), args.getOrNull(2)) }
                .getOrElse { "ERROR $it".lineSequence().first() }
        println(line)
        exitProcess(0)
    }

    private fun run(command: String, uid: Int, idList: String?): String {
        val ids = idList.orEmpty().split(',').mapNotNull(String::toIntOrNull).toSet()
        val players = players().filter { it.read("getClientUid") == uid }
        val done = mutableListOf<Int>()
        var fixed = 0
        players.forEach { player ->
            val id = player.read("getPlayerInterfaceId")
            val state = player.read("getPlayerState")
            when (command) {
                "list" ->
                    if (state == STATE_STARTED) {
                        if (player.read("getPlayerType") == TYPE_AAUDIO) fixed++ else done += id
                    }
                "pause" ->
                    if (id in ids && state == STATE_STARTED) {
                        player.control("pause")
                        done += id
                    }
                "start" ->
                    if (id in ids && state == STATE_PAUSED) {
                        player.control("start")
                        done += id
                    }
                else -> error("Unknown command")
            }
        }
        return GameAudio.formatReply(done, fixed)
    }

    private fun players(): List<AudioPlaybackConfiguration> {
        val binder =
            Class.forName("android.os.ServiceManager")
                .getMethod("getService", String::class.java)
                .invoke(null, "audio")
        val service =
            Class.forName("android.media.IAudioService\$Stub")
                .getMethod("asInterface", IBinder::class.java)
                .invoke(null, binder)!!
        val result = service.javaClass.getMethod("getActivePlaybackConfigurations").invoke(service)
        return (result as List<*>).filterIsInstance<AudioPlaybackConfiguration>()
    }

    private fun AudioPlaybackConfiguration.read(getter: String): Int =
        AudioPlaybackConfiguration::class.java.getMethod(getter).invoke(this) as Int

    private fun AudioPlaybackConfiguration.control(action: String) {
        val proxy = AudioPlaybackConfiguration::class.java.getMethod("getPlayerProxy").invoke(this)!!
        proxy.javaClass.getMethod(action).invoke(proxy)
    }
}
