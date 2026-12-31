package com.med.sleepmanager.ui.activity

import com.med.sleepmanager.data.EventHistoryStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityTimelineBuilderTest {
    @Test
    fun tellsAnUpdateFromADeviceBoot() {
        fun text(action: String) =
            ActivityTimelineBuilder.build(
                listOf(EventHistoryStore.Event(timestamp = 1L, message = "Started after $action"))
            ).single().steps.single().text

        assertEquals(
            "SleepManager was updated",
            text("android.intent.action.MY_PACKAGE_REPLACED")
        )
        assertEquals(
            "SleepManager started with the device",
            text("android.intent.action.BOOT_COMPLETED")
        )
    }

    @Test
    fun saysThatAnAppIsGoneInsteadOfWaitingForIt() {
        listOf("Wake", "Disable").forEach { reason ->
            assertEquals(
                "Tailscale is no longer installed",
                ActivityTimelineBuilder.build(
                    listOf(
                        EventHistoryStore.Event(
                            timestamp = 1L,
                            message = "$reason → Tailscale is no longer installed"
                        )
                    )
                ).single().steps.single().text
            )
        }
    }

    @Test
    fun groupsSleepAndWakeAndKeepsStepsChronological() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(
                        timestamp = 400L,
                        message =
                            "Wake → Wi-Fi restored to previous state · Bluetooth restored to previous state"
                    ),
                    EventHistoryStore.Event(
                        timestamp = 300L,
                        message = "Wake → Tailscale restored"
                    ),
                    EventHistoryStore.Event(
                        timestamp = 200L,
                        message = "Sleep → Wi-Fi off · Bluetooth off"
                    ),
                    EventHistoryStore.Event(
                        timestamp = 100L,
                        message = "Sleep → Tailscale disconnected"
                    )
                )
            )

        assertEquals(2, groups.size)
        assertEquals(ActivityTimelineKind.WAKE, groups[0].kind)
        assertEquals(
            listOf(
                "Tailscale reconnected",
                "Wi-Fi back on",
                "Bluetooth back on"
            ),
            groups[0].steps.map { it.text }
        )

        assertEquals(ActivityTimelineKind.SLEEP, groups[1].kind)
        assertEquals(
            listOf(
                "Tailscale disconnected",
                "Wi-Fi turned off",
                "Bluetooth turned off"
            ),
            groups[1].steps.map { it.text }
        )
    }

    @Test
    fun keepsOneWakeEntryWhenTheSummaryHasNoActions() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(100L, "Sleep → Battery Saver dark theme disabled"),
                    EventHistoryStore.Event(110L, "Sleep → Battery Saver enabled"),
                    EventHistoryStore.Event(120L, "Sleep → Eden audio paused"),
                    EventHistoryStore.Event(200L, "Wake → Eden audio resumed"),
                    EventHistoryStore.Event(205L, "Wake → full screen restored"),
                    EventHistoryStore.Event(206L, "Wake → deep sleep 99% of 13h 25m, 1% battery used"),
                    EventHistoryStore.Event(210L, "Wake → Battery Saver restored"),
                    EventHistoryStore.Event(220L, "Wake"),
                    EventHistoryStore.Event(230L, "Wake → PServer radios restored")
                )
            )

        assertEquals(
            listOf(ActivityTimelineKind.WAKE, ActivityTimelineKind.SLEEP),
            groups.map { it.kind }
        )
        assertEquals(
            listOf("Eden audio resumed", "Full screen restored", "Deep sleep 99% of 13h 25m, 1% battery used", "Battery Saver turned off again", "Wi-Fi and Bluetooth back as before"),
            groups[0].steps.map { it.text }
        )
        assertEquals(
            listOf("Battery Saver turned on", "Eden audio paused"),
            groups[1].steps.map { it.text }
        )
    }

    @Test
    fun aWakeWithoutChangesIsStillShown() {
        val group =
            ActivityTimelineBuilder.build(listOf(EventHistoryStore.Event(100L, "Wake"))).single()
        assertEquals(ActivityTimelineKind.WAKE, group.kind)
        assertEquals(listOf("Nothing to turn back on"), group.steps.map { it.text })
    }

    @Test
    fun aProxyThatCannotBeControlledSaysWhatToDo() {
        fun text(reason: String) =
            ActivityTimelineBuilder.build(
                listOf(EventHistoryStore.Event(100L, "Sleep → RAOfflineProxy unavailable · $reason"))
            ).single().steps.single().text

        assertEquals(
            "RAOfflineProxy was left running: allow SleepManager to control it",
            text("RAOfflineProxy control permission is missing")
        )
        assertEquals(
            "RAOfflineProxy was left running: set its battery usage to Unrestricted",
            text("RAOfflineProxy battery usage must be Unrestricted")
        )
        assertEquals(
            "RAOfflineProxy was left running: SleepManager could not control it",
            text("RAOfflineProxy Automation API provider is unavailable")
        )
        assertTrue(ActivityEntries.isProblem(text("RAOfflineProxy control permission is missing")))
    }

    @Test
    fun aProxyWaitThatEndsLateStaysInTheSameSleep() {
        val minute = 60_000L
        val entry =
            ActivityEntries.from(
                ActivityTimelineBuilder.build(
                    listOf(
                        EventHistoryStore.Event(minute, "Sleep → RAOfflineProxy queue busy · Wi-Fi kept available"),
                        EventHistoryStore.Event(9 * minute, "Sleep → RAOfflineProxy wait ended · left running"),
                        EventHistoryStore.Event(9 * minute + 100L, "Sleep → Wi-Fi off"),
                        EventHistoryStore.Event(60 * minute, "Wake → Wi-Fi restored")
                    )
                )
            ).single()

        assertEquals(minute, entry.startedAt)
        assertEquals(60 * minute, entry.endedAt)
        assertEquals("RAOfflineProxy took too long and was left running", entry.summary)
        assertEquals(
            listOf(
                "Waiting for RAOfflineProxy to finish",
                "Wi-Fi stays on for up to 5 minutes",
                "RAOfflineProxy took too long and was left running",
                "Wi-Fi turned off",
                "Wi-Fi back on"
            ),
            entry.steps.map { it.text }
        )
    }

    @Test
    fun hidesTechnicalConfirmationButKeepsRawSequenceUseful() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(
                        100L,
                        "Sleep → RAOfflineProxy STOP accepted · restore owned"
                    ),
                    EventHistoryStore.Event(
                        110L,
                        "Sleep → RAOfflineProxy gate complete · STOP confirmed"
                    ),
                    EventHistoryStore.Event(
                        120L,
                        "Sleep → Wi-Fi off"
                    )
                )
            )

        assertEquals(1, groups.size)
        assertEquals(
            listOf(
                "RAOfflineProxy stopped",
                "Wi-Fi turned off"
            ),
            groups.single().steps.map { it.text }
        )
    }

    @Test
    fun hidesRadioBackendAndExternalPowerImplementationDetails() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(
                        100L,
                        "Sleep → Battery Saver deferred · external power · " +
                            "Wi-Fi off · Bluetooth off · radio=PServer"
                    )
                )
            )

        assertEquals(
            listOf(
                "Battery Saver not used while charging",
                "Wi-Fi turned off",
                "Bluetooth turned off"
            ),
            groups.single().steps.map { it.text }
        )
    }

    @Test
    fun directRadioFailureUsesPlainLanguageWithoutBackendName() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(
                        100L,
                        "Sleep → Wi-Fi unchanged · Bluetooth unchanged · " +
                            "radio=PServer · radioError"
                    )
                )
            )

        assertEquals(
            listOf(
                "Wi-Fi was already off",
                "Bluetooth was already off",
                "Wi-Fi and Bluetooth could not be changed"
            ),
            groups.single().steps.map { it.text }
        )
    }

    @Test
    fun pendingRestoresHideTechnicalBackendDetails() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(
                        100L,
                        "Wake → PServer radios restore pending"
                    ),
                    EventHistoryStore.Event(
                        110L,
                        "Wake → RAOfflineProxy restore pending · endpoint timeout"
                    ),
                    EventHistoryStore.Event(
                        120L,
                        "Recovery → PServer sleep radio state re-apply failed"
                    )
                )
            )

        val texts = groups.flatMap { it.steps }.map { it.text }
        assertTrue("Wi-Fi and Bluetooth could not be restored yet" in texts)
        assertTrue("RAOfflineProxy could not be restored yet" in texts)
        assertTrue(
            "Wi-Fi and Bluetooth sleep state could not be restored" in texts
        )
        assertTrue(texts.none { "PServer" in it })
        assertTrue(texts.none { "endpoint" in it })
    }

    @Test
    fun recoveryMessagesUsePlainLanguage() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(
                        100L,
                        "Helper reconciliation → replayed cycle 42 attempt 1"
                    ),
                    EventHistoryStore.Event(
                        110L,
                        "Helper reconciliation → no acknowledgement after 3 attempts"
                    )
                )
            )

        assertEquals(ActivityTimelineKind.WAKE, groups.single().kind)
        assertEquals(
            listOf("Wi-Fi or Bluetooth may still be off, check Android settings"),
            groups.single().steps.map { it.text }
        )
    }
    @Test
    fun confirmedSyncthingIsShownBeforeDisruptiveSleepActions() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(
                        100L,
                        "Sleep → RAOfflineProxy STOP accepted · restore owned"
                    ),
                    EventHistoryStore.Event(
                        110L,
                        "Sleep → Syncthing STOP confirmed"
                    ),
                    EventHistoryStore.Event(
                        120L,
                        "Sleep → Battery Saver deferred · external power"
                    ),
                    EventHistoryStore.Event(
                        130L,
                        "Sleep → Wi-Fi off · Bluetooth off · Syncthing STOP confirmed · radio=PServer"
                    )
                )
            )

        assertEquals(
            listOf(
                "RAOfflineProxy stopped",
                "Syncthing paused",
                "Battery Saver not used while charging",
                "Wi-Fi turned off",
                "Bluetooth turned off"
            ),
            groups.single().steps.map { it.text }
        )
    }

    @Test
    fun legacyCombinedSleepSummaryMovesSyncthingAheadOfRadios() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(
                        100L,
                        "Sleep → Wi-Fi off · Bluetooth off · Syncthing STOP confirmed · radio=PServer"
                    )
                )
            )

        assertEquals(
            listOf(
                "Syncthing paused",
                "Wi-Fi turned off",
                "Bluetooth turned off"
            ),
            groups.single().steps.map { it.text }
        )
    }

    @Test
    fun onlyRealMemoryShortageIsShown() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(100L, "Memory trim → onTrimMemory level=15"),
                    EventHistoryStore.Event(
                        200L,
                        "Memory pressure → Android lowMemory=true · onLowMemory"
                    )
                )
            )

        assertEquals(
            listOf("Android was low on memory"),
            groups.single().steps.map { it.text }
        )
    }

    @Test
    fun sleepSaysWhyWirelessWasLeftAlone() {
        val groups =
            ActivityTimelineBuilder.build(
                listOf(
                    EventHistoryStore.Event(
                        100L,
                        "Sleep → wireless setup incomplete · Wi-Fi and Bluetooth"
                    ),
                    EventHistoryStore.Event(101L, "Sleep")
                )
            )

        assertEquals(ActivityTimelineKind.SLEEP, groups.single().kind)
        assertEquals(
            listOf(
                "Wi-Fi and Bluetooth left unchanged: setup was not finished yet"
            ),
            groups.single().steps.map { it.text }
        )
    }

    @Test
    fun aRetriedRestoreIsOnlyShownWhenItFails() {
        val retry =
            EventHistoryStore.Event(
                100L,
                "Helper reconciliation → replayed cycle 42 attempt 2"
            )

        val restored =
            ActivityTimelineBuilder.build(
                listOf(
                    retry,
                    EventHistoryStore.Event(101L, "Wake → Wi-Fi restored to previous state")
                )
            )
        assertEquals(ActivityTimelineKind.WAKE, restored.single().kind)
        assertEquals(listOf("Wi-Fi back on"), restored.single().steps.map { it.text })

        val failed =
            ActivityTimelineBuilder.build(
                listOf(
                    retry,
                    EventHistoryStore.Event(
                        101L,
                        "Helper reconciliation → no acknowledgement after 3 attempts"
                    )
                )
            )
        assertEquals(
            listOf("Wi-Fi or Bluetooth may still be off, check Android settings"),
            failed.single().steps.map { it.text }
        )
    }

    @Test
    fun aLongWaitForSlotStaysInTheSameSleep() {
        val minute = 60_000L
        val groups = ActivityTimelineBuilder.build(
            listOf(
                EventHistoryStore.Event(0L, "Sleep → waiting for slot. · download"),
                EventHistoryStore.Event(24 * minute, "Sleep → slot. finished · 24 min"),
                EventHistoryStore.Event(24 * minute + 10L, "Sleep → Wi-Fi OFF · Bluetooth unchanged")
            )
        )
        val steps = groups.single().steps.map { it.text }
        assertEquals(ActivityTimelineKind.SLEEP, groups.single().kind)
        assertEquals(
            listOf("Waiting for slot. to finish", "slot. finished after 24 min"),
            steps.take(2)
        )
    }

    @Test
    fun aWaitForSlotThatDidNotEndWellIsExplained() {
        fun text(message: String) =
            ActivityTimelineBuilder.build(listOf(EventHistoryStore.Event(0L, message)))
                .single().steps.single().text

        assertEquals(
            "slot. was still busy after 30 min",
            text("Sleep → slot. still busy · 30 min")
        )
        assertEquals("slot. closed before it finished", text("Sleep → slot. stopped answering · 4 s"))
    }
}
