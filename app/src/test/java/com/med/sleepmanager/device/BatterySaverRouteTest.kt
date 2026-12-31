package com.med.sleepmanager.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Each route confirms every write by reading it back. */
class BatterySaverRouteTest {
    private enum class Device { WORKS, REFUSES, UNREADABLE }

    private val constants = "advertise_is_enabled=true,enable_night_mode=false"

    /** Commands always report success, as the firmware runners do. */
    private fun commands(device: Device, settings: MutableMap<String, String> = mutableMapOf()) =
        BatterySaverCommands { command ->
            val words = command.split(" ", limit = 5)
            when {
                command.startsWith("cmd power set-mode") -> {
                    if (device == Device.WORKS) settings["low_power"] = words[3]
                    Result.success("")
                }
                words[1] == "get" ->
                    if (device == Device.UNREADABLE) Result.success("")
                    else Result.success(settings[words[3]] ?: "null")
                else -> {
                    if (device == Device.WORKS) {
                        if (words[1] == "put") settings[words[3]] = words[4]
                        else settings.remove(words[3])
                    }
                    Result.success("")
                }
            }
        }

    private fun settings(
        device: Device,
        settings: MutableMap<String, String> = mutableMapOf()
    ): BatterySaverSettings {
        var clock = 0L
        return BatterySaverSettings(
            read = { key ->
                if (device == Device.UNREADABLE) throw SecurityException(key)
                settings[key]
            },
            write = { key, value ->
                if (device == Device.WORKS) {
                    if (value == null) settings.remove(key) else settings[key] = value
                }
                true
            },
            isPowerSaveMode = {
                if (device == Device.UNREADABLE) null else settings["low_power"] == "1"
            },
            now = { clock },
            sleep = { clock += it }
        )
    }

    private fun routes(
        device: Device,
        settings: Map<String, String> = emptyMap()
    ): List<BatterySaverRoute> =
        listOf(
            commands(device, settings.toMutableMap()),
            settings(device, settings.toMutableMap())
        )

    @Test
    fun confirmed() {
        routes(Device.WORKS, mapOf("low_power_sticky" to "1")).forEach { route ->
            assertTrue(route.setEnabled(true))
            assertTrue(route.setEnabled(false))
            assertTrue(route.clearSticky())
            assertEquals(PolicyWriteResult.APPLIED, route.setConstants(constants))
            assertEquals(constants, route.constants().getOrThrow())
            assertEquals(PolicyWriteResult.APPLIED, route.setConstants(null))
            assertNull(route.constants().getOrThrow())
        }
    }

    @Test
    fun acceptedButNotApplied() {
        routes(Device.REFUSES, mapOf("low_power_sticky" to "1", "low_power" to "0")).forEach {
            assertFalse(it.setEnabled(true))
            assertFalse(it.clearSticky())
            assertEquals(PolicyWriteResult.NOT_APPLIED, it.setConstants(constants))
        }
        routes(Device.REFUSES, mapOf("low_power" to "1", "battery_saver_constants" to constants))
            .forEach {
                assertFalse(it.setEnabled(false))
                assertEquals(PolicyWriteResult.NOT_APPLIED, it.setConstants(null))
            }
    }

    @Test
    fun unreadableIsNeverTakenForSuccessOrUnset() {
        routes(Device.UNREADABLE).forEach { route ->
            assertFalse(route.setEnabled(true))
            assertFalse(route.setEnabled(false))
            assertFalse(route.clearSticky())
            assertEquals(PolicyWriteResult.UNKNOWN, route.setConstants(constants))
            assertEquals(PolicyWriteResult.UNKNOWN, route.setConstants(null))
            assertTrue(route.constants().isFailure)
        }
    }

    @Test
    fun aRefusedRequestDoesNotTakeEffectAfterTheWake() {
        val written = mutableListOf<String?>()
        var clock = 0L
        val route =
            BatterySaverSettings(
                read = { null },
                write = { _, value -> written += value; true },
                isPowerSaveMode = { false },
                now = { clock },
                sleep = { clock += it }
            )

        assertFalse(route.setEnabled(true))
        assertEquals(listOf<String?>("1", "0"), written)
    }

    @Test
    fun aWriteThatThrowsIsAFailureOnBothRoutes() {
        val failing =
            listOf(
                BatterySaverCommands { Result.failure(IllegalStateException("no runner")) },
                BatterySaverSettings(
                    read = { "1" },
                    write = { _, _ -> throw SecurityException("no permission") },
                    isPowerSaveMode = { true }
                )
            )
        failing.forEach {
            assertFalse(it.setEnabled(true))
            assertFalse(it.clearSticky())
        }
    }
}
