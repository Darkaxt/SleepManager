package com.med.sleepmanager.ui.activity

import com.med.sleepmanager.data.EventHistoryStore
import com.med.sleepmanager.rules.WirelessSetupRules

internal enum class ActivityTimelineKind {
    SLEEP,
    WAKE,
    /** Work that ends while the device sleeps, and belongs to that sleep. */
    MAINTENANCE,
    PROTECTION,
    /** The charger was connected or removed during a sleep. */
    POWER,
    RECOVERY,
    SYSTEM
}

internal data class ActivityTimelineStep(
    val timestamp: Long,
    val text: String
)

internal data class ActivityTimelineGroup(
    val kind: ActivityTimelineKind,
    val startedAt: Long,
    val endedAt: Long,
    val steps: List<ActivityTimelineStep>
) {
    /** The conditions were not met: nothing was changed, so no wake follows. */
    val skippedSleep: Boolean
        get() = steps.any { it.text.startsWith(ActivityTimelineBuilder.SKIPPED) }
}

/**
 * Converts the raw diagnostic event stream into a user-facing timeline.
 *
 * Raw EventHistoryStore messages are intentionally left untouched so Copy log
 * and diagnostics retain the full technical detail. This formatter is UI-only.
 */
internal object ActivityTimelineBuilder {
    private const val GROUP_GAP_MS = 5L * 60L * 1000L

    /** Shown only when a sleep or wake changed nothing else. */
    const val NOTHING_TO_TURN_OFF = "Nothing to turn off"
    const val NOTHING_TO_TURN_ON = "Nothing to turn back on"
    const val RADIOS_RESTORED = "Wi-Fi and Bluetooth back as before"
    const val TURNED_OFF = " turned off"
    const val BACK_ON = " back on"

    private const val CHARGER_CONNECTED = "External power connected →"
    const val SKIPPED = "Nothing changed: "
    private const val SLOT_FINISHED = "Sleep → slot. finished"
    private const val SLOT_STILL_BUSY = "Sleep → slot. still busy"
    private const val SLOT_NO_ANSWER = "Sleep → slot. stopped answering"
    private val SLOT_ENDED = listOf(SLOT_FINISHED, SLOT_STILL_BUSY, SLOT_NO_ANSWER)
    private const val WIFI_WAITS = "Wi-Fi stays on for up to 5 minutes"
    private val NOTHING = setOf(NOTHING_TO_TURN_OFF, NOTHING_TO_TURN_ON)

    fun build(
        events: List<EventHistoryStore.Event>
    ): List<ActivityTimelineGroup> {
        if (events.isEmpty()) return emptyList()

        data class MutableGroup(
            val kind: ActivityTimelineKind,
            val startedAt: Long,
            var endedAt: Long,
            val steps: MutableList<ActivityTimelineStep>,
            val skippedSleep: Boolean
        )

        val groups = mutableListOf<MutableGroup>()

        events
            .sortedBy { it.timestamp }
            .forEach { event ->
                val texts = friendlyTexts(event.message)
                if (texts.isEmpty()) return@forEach

                val kind = kindFor(event.message)
                val skippedSleep = event.message.startsWith("Sleep skipped →")
                val previous = groups.lastOrNull()
                val group =
                    if (
                        previous != null &&
                        previous.kind == kind &&
                        !skippedSleep &&
                        !previous.skippedSleep &&
                        (
                            event.timestamp - previous.endedAt <= GROUP_GAP_MS ||
                                // However long slot. took, it is still the same sleep.
                                SLOT_ENDED.any(event.message::startsWith)
                        )
                    ) {
                        previous
                    } else {
                        MutableGroup(
                            kind = kind,
                            startedAt = event.timestamp,
                            endedAt = event.timestamp,
                            steps = mutableListOf(),
                            skippedSleep = skippedSleep
                        ).also(groups::add)
                    }

                group.endedAt = event.timestamp
                texts.forEach { text ->
                    if (group.steps.none { it.text == text }) {
                        group.steps +=
                            ActivityTimelineStep(
                                timestamp = event.timestamp,
                                text = text
                            )
                    }
                }
            }

        return groups
            .map {
                ActivityTimelineGroup(
                    kind = it.kind,
                    startedAt = it.startedAt,
                    endedAt = it.endedAt,
                    steps =
                        if (it.steps.size > 1) {
                            it.steps.filterNot { step -> step.text in NOTHING }
                        } else {
                            it.steps.toList()
                        }
                )
            }
            .asReversed()
    }

    private fun kindFor(message: String): ActivityTimelineKind =
        when {
            // Comes minutes later: it still belongs to the sleep that started before.
            message.startsWith("Sleep → RAOfflineProxy wait ended") ->
                ActivityTimelineKind.MAINTENANCE

            message == "Sleep" ||
                message.startsWith("Sleep →") ||
                message.startsWith("Sleep skipped →") ->
                ActivityTimelineKind.SLEEP

            message.startsWith("Sleep power ") ||
                message.startsWith(CHARGER_CONNECTED) ->
                ActivityTimelineKind.POWER

            message == "Wake" ||
                message.startsWith("Wake →") ->
                ActivityTimelineKind.WAKE

            message.startsWith("Closed-lid") ||
                message.startsWith("Lid closed") ||
                message.startsWith("Dock →") ||
                message.startsWith("Protection →") ->
                ActivityTimelineKind.PROTECTION

            // Only happens once the device is awake and radios should be back.
            message.startsWith("Helper reconciliation →") ->
                ActivityTimelineKind.WAKE

            message.startsWith("Recovery →") ->
                ActivityTimelineKind.RECOVERY

            else -> ActivityTimelineKind.SYSTEM
        }

    private fun friendlyTexts(message: String): List<String> {
        when {
            message.startsWith("Helper result ignored · stale cycle") ->
                return emptyList()

            message.startsWith("Sleep → RAOfflineProxy gate complete") ->
                return emptyList()

            message.startsWith("SleepManager enabled • Quick Settings") ->
                return listOf("SleepManager enabled from Quick Settings")

            // SleepManager itself was on screen: that tells the user nothing.
            message == "Sleep" || message == "Sleep → SleepManager left running" ->
                return listOf(NOTHING_TO_TURN_OFF)

            message == "Wake" ->
                return listOf(NOTHING_TO_TURN_ON)

            message == "SleepManager enabled" ->
                return listOf("SleepManager enabled")

            message == "SleepManager disabled" ->
                return listOf("SleepManager disabled")

            message.startsWith("Setup finished") ->
                return listOf("Setup completed")

            message.startsWith("Quick Settings → Unable to start") ->
                return listOf("SleepManager could not start from Quick Settings")

            message.startsWith("Started after ") && message.endsWith("PACKAGE_REPLACED") ->
                return listOf("SleepManager was updated")

            message.startsWith("Started after ") ->
                return listOf("SleepManager started with the device")

            message.startsWith("Closed-lid false wake suppressed") ->
                return listOf(
                    "False wake detected while the lid was closed",
                    "Device returned to sleep"
                )

            message.startsWith("Protection → device returned to sleep") ->
                return listOf("Device returned to sleep")

            message.startsWith("Dock → display disconnected") ->
                return listOf(
                    "External display disconnected",
                    "Device kept awake"
                )

            // Asking the Helper again is routine when it is slow to answer. If
            // it never does, "no acknowledgement" below says so.
            message.startsWith("Helper reconciliation → replayed cycle") ->
                return emptyList()

            message.startsWith(
                "Helper reconciliation → no acknowledgement"
            ) ->
                return listOf("Wi-Fi or Bluetooth may still be off, check Android settings")

            message.startsWith(
                "Helper reconciliation → replay could not be sent"
            ) ->
                return listOf("The Helper did not answer: Wi-Fi or Bluetooth may still be off")

            message.startsWith(
                "Recovery → PServer sleep radio state re-applied"
            ) ->
                return listOf("Wi-Fi and Bluetooth sleep state restored")

            message.startsWith(
                "Recovery → PServer sleep radio state re-apply failed"
            ) ->
                return listOf(
                    "Wi-Fi and Bluetooth sleep state could not be restored"
                )

            message.startsWith(
                "Recovery → service restarted · transaction resumed"
            ) ->
                return listOf(
                    "SleepManager restarted",
                    "Sleep protection resumed"
                )

            message.startsWith("Recovery → service restarted") ->
                return listOf("SleepManager restarted")

            message.startsWith("Recovery → pending restore forgotten") ->
                return listOf("Pending restoration cleared")

            message.startsWith("Sleep skipped →") ->
                return listOf(
                    SKIPPED + message.substringAfter("→").trim().replace(" · ", ", ")
                )

            message.startsWith(
                "Sleep → Syncthing STOP not confirmed"
            ) ->
                return listOf("Syncthing pause could not be confirmed")

            message.startsWith("Sleep → waiting for slot.") ->
                return listOf("Waiting for slot. to finish")

            message.startsWith(SLOT_FINISHED) ->
                return listOf("slot. finished after ${message.substringAfter(" · ")}")

            message.startsWith(SLOT_STILL_BUSY) ->
                return listOf("slot. was still busy after ${message.substringAfter(" · ")}")

            message.startsWith(SLOT_NO_ANSWER) ->
                return listOf("slot. closed before it finished")

            message.startsWith(
                "Sleep → RAOfflineProxy STOP accepted"
            ) ->
                return listOf("RAOfflineProxy stopped")

            message.startsWith("Sleep → RAOfflineProxy queue busy") ->
                return listOf("Waiting for RAOfflineProxy to finish", WIFI_WAITS)

            message.startsWith(
                "Sleep → RAOfflineProxy STOP confirmation timed out"
            ) ->
                return listOf("RAOfflineProxy did not stop in time", WIFI_WAITS)

            message.startsWith("Sleep → RAOfflineProxy STOP not safely owned") ->
                return listOf("RAOfflineProxy could not be stopped", WIFI_WAITS)

            message.startsWith("Sleep → RAOfflineProxy wait ended") ->
                return listOf(
                    if (message.endsWith("still stopping")) {
                        "RAOfflineProxy took too long to stop"
                    } else {
                        "RAOfflineProxy took too long and was left running"
                    }
                )

            message.startsWith("Sleep → RAOfflineProxy status unavailable") ->
                return listOf("Waiting for RAOfflineProxy to answer", WIFI_WAITS)

            message.startsWith("Sleep → unsupported RAOfflineProxy") ->
                return listOf("RAOfflineProxy was left running: this version is not supported")

            message.startsWith("Sleep → RAOfflineProxy not installed") ->
                return listOf("RAOfflineProxy skipped")

            message.startsWith("Sleep → RAOfflineProxy unavailable") ->
                return listOf(
                    "RAOfflineProxy was left running: " +
                        when {
                            message.contains("permission is missing") ->
                                "allow SleepManager to control it"
                            message.contains("must be Unrestricted") ->
                                "set its battery usage to Unrestricted"
                            else -> "SleepManager could not control it"
                        }
                )

            message.startsWith("Sleep → Helper cycle mismatch") ->
                return listOf("Wi-Fi and Bluetooth sleep action skipped")

            message.startsWith(WirelessSetupRules.EVENT_PREFIX) ->
                return listOf(
                    "${message.substringAfter(" · ")} left unchanged: setup was not finished yet"
                )

            message.startsWith("Sleep → radio control unavailable") ->
                return listOf("Wi-Fi and Bluetooth left unchanged")

            message.startsWith("Sleep power disconnected →") ->
                return listOf(
                    friendlyAction(
                        message.substringAfter("→").trim(),
                        ActivityTimelineKind.SLEEP
                    )
                )

            message == "$CHARGER_CONNECTED Battery Saver restore failed" ->
                return listOf("Battery Saver could not be restored")

            message == "$CHARGER_CONNECTED Battery Saver restored" ||
                message.startsWith("Sleep power connected →") ->
                return listOf("Battery Saver turned off when charging started")

            message.startsWith(CHARGER_CONNECTED) ->
                return emptyList()

            message.startsWith("Lid closed dock →") ->
                return listOf("Charging Separation left unchanged while docked")

            message.startsWith("Lid closed →") ->
                return listOf(
                    friendlyAction(
                        message.substringAfter("→").trim(),
                        ActivityTimelineKind.PROTECTION
                    )
                )

            message.endsWith(" is no longer installed") ->
                return listOf(message.substringAfter("→").trim())

            message.startsWith("Wake → RAOfflineProxy restore pending") ->
                return listOf("RAOfflineProxy could not be restored yet")

            message.startsWith("Wake → Syncthing restore pending") ->
                return listOf("Syncthing could not resume yet")

            message.startsWith("Wake → Tailscale restore pending") ->
                return listOf("Tailscale could not reconnect yet")

            message.startsWith("Wake →") ->
                return message.substringAfter("→")
                    .split(" · ")
                    .map { friendlyAction(it.trim(), ActivityTimelineKind.WAKE) }
                    .filter { it.isNotBlank() }
                    .ifEmpty { listOf(NOTHING_TO_TURN_ON) }

            message.startsWith("Sleep →") ->
                return orderedSleepActions(
                    message.substringAfter("→")
                        .split(" · ")
                        .map(String::trim)
                )
                    .map { friendlyAction(it, ActivityTimelineKind.SLEEP) }
                    .filter { it.isNotBlank() }

            message.startsWith("Disable → Battery Saver restore retries exhausted") ->
                return listOf("Battery Saver could not be restored")

            message.startsWith(
                "Disable → Charging Separation restore retries exhausted"
            ) ->
                return listOf("Charging Separation could not be restored")

            message.startsWith("Disable → system setting restore pending") ->
                return listOf("Some settings could not be restored yet")

            message.startsWith("Disable → PServer radios restored") ->
                return listOf("Wi-Fi and Bluetooth restored")

            message.startsWith("Disable → PServer radios restore pending") ->
                return listOf("Wi-Fi and Bluetooth could not be restored yet")

            message.startsWith("Disable → Helper restore pending") ->
                return listOf("Wi-Fi and Bluetooth restoration is still pending")

            message.startsWith("Disable → RAOfflineProxy restored") ->
                return listOf("RAOfflineProxy restored")

            message.startsWith("Disable → RAOfflineProxy restore pending") ->
                return listOf("RAOfflineProxy could not be restored yet")

            message.startsWith("Disable → Syncthing restore pending") ->
                return listOf("Syncthing could not resume yet")

            message.startsWith("Disable → Tailscale restore pending") ->
                return listOf("Tailscale could not reconnect yet")

            message.startsWith("Disable →") ->
                return listOf(
                    "SleepManager is restoring settings before turning off"
                )

            message == "Syncthing restore pending" ->
                return listOf("Syncthing could not be restored yet")

            message.startsWith("Memory pressure → Android lowMemory=true") ->
                return listOf("Android was low on memory")

            message.startsWith("Memory trim →") ||
                message.startsWith("Memory pressure → onTrimMemory") ||
                message.startsWith("Memory pressure → onLowMemory") ->
                // Routine, and nothing to act on: only useful in the copied log.
                return emptyList()

            message.startsWith("Closed-lid monitoring unavailable") ->
                return listOf("Lid monitoring is unavailable")
        }

        return listOf(message)
    }

    private fun orderedSleepActions(actions: List<String>): List<String> {
        val syncthing =
            actions.filter {
                it.startsWith("Syncthing STOP") ||
                    it == "state unverified"
            }
        if (syncthing.isEmpty()) return actions

        val remaining =
            actions.filterNot {
                it.startsWith("Syncthing STOP") ||
                    it == "state unverified"
            }
        return syncthing + remaining
    }

    private fun friendlyAction(
        action: String,
        phase: ActivityTimelineKind
    ): String =
        when {
            action == "Wi-Fi off" -> "Wi-Fi turned off"
            action == "Wi-Fi unchanged" -> if (phase == ActivityTimelineKind.WAKE) "" else "Wi-Fi was already off"
            action.startsWith("Wi-Fi restored") -> "Wi-Fi$BACK_ON"
            action.startsWith("Wi-Fi toggle failed") ->
                "Wi-Fi could not be changed"
            action == "Airplane mode is enabled" -> "Airplane mode is on"

            action == "Bluetooth off" -> "Bluetooth turned off"
            action == "Bluetooth unchanged" ->
                if (phase == ActivityTimelineKind.WAKE) "" else "Bluetooth was already off"
            action.startsWith("Bluetooth restored") -> "Bluetooth$BACK_ON"

            action == "Battery Saver enabled" -> "Battery Saver turned on"
            action == "Battery Saver deferred · external power" ->
                "Battery Saver not used while charging"
            action == "Battery Saver deferred" ->
                "Battery Saver not used while charging"
            action == "external power" -> ""
            action == "Battery Saver enable failed" ->
                "Battery Saver could not be turned on"
            // SleepManager only owns Battery Saver when it was off before.
            action == "Battery Saver restored" -> "Battery Saver turned off again"
            action.startsWith("Battery Saver dark theme") -> ""
            action == "Battery Saver restore failed" ->
                "Battery Saver could not be restored"

            action == "Charging Separation disabled" ->
                "Charging Separation disabled"
            action == "Charging Separation disable failed" ->
                "Charging Separation could not be disabled"
            action == "Charging Separation restored" ->
                "Charging Separation restored"
            action == "Charging Separation restore failed" ->
                "Charging Separation could not be restored"

            action == "Tailscale disconnected" -> "Tailscale disconnected"
            action == "Tailscale unchanged" ->
                "Tailscale was already disconnected"
            action == "Tailscale restored" -> "Tailscale reconnected"

            action.startsWith("deep sleep ") ||
                action.startsWith("kept awake by ") ||
                action == "charging can prevent deep sleep" ->
                action.replaceFirstChar(Char::uppercase)

            action == "full screen restored" -> "Full screen restored"
            action == "full screen could not be restored" ->
                "Full screen could not be restored"

            action == "audio still active" ->
                "Audio is still keeping the device awake"

            action == "previous state unknown" -> ""
            action == "radio=PServer" -> ""
            action == "radioError" ->
                "Wi-Fi and Bluetooth could not be changed"

            action == "Syncthing STOP confirmed" -> "Syncthing paused"
            action == "Syncthing STOP not sent" -> "Syncthing left unchanged"
            action == "Syncthing STOP sent" -> "Pausing Syncthing"
            action.startsWith("Syncthing STOP sent") ->
                "Syncthing pause requested"
            action == "state unverified" ->
                "Syncthing state could not be confirmed"
            action.startsWith("Syncthing STOP not") ->
                "Syncthing pause could not be confirmed"
            action == "Syncthing FOLLOW sent" -> "Syncthing resumed"

            action.startsWith("PServer radios restore pending") ->
                "Wi-Fi and Bluetooth could not be restored yet"

            action.startsWith("PServer radios restored") ->
                if (phase == ActivityTimelineKind.WAKE) {
                    RADIOS_RESTORED
                } else {
                    "Wi-Fi and Bluetooth prepared for sleep"
                }

            action == "Helper restore pending" ->
                "Restoring Wi-Fi and Bluetooth"

            else ->
                action
                    .replace("STOP", "stop")
                    .replace("FOLLOW", "resume")
                    .replace("restore owned", "will be restored on wake")
        }
}
