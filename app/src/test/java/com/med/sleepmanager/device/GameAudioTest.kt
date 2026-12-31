package com.med.sleepmanager.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameAudioTest {
    private val apk = "/data/app/~~UgHv_VPF6f==/com.med.sleepmanager-eXkt0TuxqO==/base.apk"
    private val game = PausedGame("dev.eden.eden_emulator", 10114, listOf(103, 111))
    private val commands = mutableListOf<String>()

    private fun audio(apkPath: String = apk, reply: (String) -> String?) =
        GameAudio(apkPath) { command ->
            commands += command
            Result.success(reply(command))
        }

    @Test fun listsPausesAndRestartsPlayers() {
        val audio = audio { if (it.startsWith("pidof")) "21808" else "OK [103,111] 0\n" }
        assertEquals(GameAudio.Players(listOf(103, 111), 0), audio.playing(10114))
        assertTrue(audio.pause(game))
        assertEquals(GameResumeResult.RESUMED, audio.resume(game))
        val tool = "CLASSPATH=$apk app_process /system/bin com.med.sleepmanager.device.GameAudioTool"
        assertEquals(
            listOf(
                "$tool list 10114",
                "$tool pause 10114 103,111",
                "$tool start 10114 103,111",
                "pidof -s dev.eden.eden_emulator"
            ),
            commands
        )
        // The system shell drops longer commands.
        assertTrue(commands.all { it.length < 300 })
    }

    @Test fun nothingPausedIsNotASuccess() {
        assertFalse(audio { "OK [] 0" }.pause(game))
    }

    @Test fun anErrorOrNoAnswerIsAFailureSoResumeIsRetried() {
        listOf("ERROR java.lang.SecurityException", null, "").forEach { reply ->
            assertNull(audio { reply }.playing(10114))
            assertEquals(GameResumeResult.FAILED, audio { reply }.resume(game))
        }
    }

    @Test fun tellsWhenTheGameWasClosedDuringSleep() {
        val audio = audio { if (it.startsWith("pidof")) null else "OK [] 0" }
        assertEquals(GameResumeResult.CLOSED_DURING_SLEEP, audio.resume(game))
    }

    @Test fun anUnexpectedApkPathNeverReachesTheShell() {
        assertNull(audio("/data/app/a b;reboot/base.apk") { "OK [] 0" }.playing(10114))
        assertTrue(commands.isEmpty())
    }

    @Test fun repliesRoundTrip() {
        listOf(GameAudio.Players(listOf(1, 22), 3), GameAudio.Players(emptyList(), 0)).forEach {
            assertEquals(it, GameAudio.parseReply(GameAudio.formatReply(it.ids, it.fixed)))
        }
    }

    @Test fun storedStateRoundTripsAndRejectsDamage() {
        assertEquals(game, PausedGame.decode(game.encode()))
        listOf("", "a.b|x|1", "a.b|12|", "a b.c|12|1", "a.b|0|1", "a.b|12|/sys/x", "a.b|12|1,x")
            .forEach { assertNull(it, PausedGame.decode(it)) }
    }
}
