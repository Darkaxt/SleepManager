package com.med.sleepmanager.integration

import com.med.sleepmanager.rules.SlotStatus
import com.med.sleepmanager.rules.SlotWork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SlotControllerTest {
    @Test
    fun readsWhatSlotIsDoing() {
        assertEquals(
            SlotStatus(setOf(SlotWork.SAVE, SlotWork.DOWNLOAD)),
            parse("""{"apiVersion":1,"busy":true,"work":["save","download"]}""")
        )
        assertEquals(SlotStatus(emptySet()), parse("""{"apiVersion":1,"busy":false,"work":["save"]}"""))
        assertEquals(SlotStatus(emptySet()), parse("""{"apiVersion":1,"busy":false}"""))
    }

    @Test
    fun aNewKindOfWorkStillCounts() {
        assertEquals(
            SlotStatus(setOf(SlotWork.OTHER)),
            parse("""{"apiVersion":1,"busy":true,"work":["states"],"percent":40}""")
        )
        assertEquals(SlotStatus(setOf(SlotWork.OTHER)), parse("""{"apiVersion":1,"busy":true}"""))
    }

    @Test
    fun anythingElseIsNoAnswer() {
        listOf(null, "", "busy", "{}", """{"busy":true}""", """{"apiVersion":2,"busy":true}""", """{"apiVersion":1}""")
            .forEach { assertNull(it, parse(it)) }
    }

    @Test
    fun slotIsNeverClosed() {
        assertEquals(
            setOf("org.example.game"),
            ManagedApps.closable(
                chosen = setOf("org.example.game", "com.example.sync", "fyi.slot.konkr", "fyi.slot.konkr.beta"),
                managed = setOf("com.example.sync")
            )
        )
    }

    private fun parse(raw: String?) = SlotController.parseStatus(raw)
}
