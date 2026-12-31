package com.med.sleepmanager.service

import com.med.sleepmanager.FakeContext
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.RaOfflineProxyController
import com.med.sleepmanager.integration.TailscaleTargetPolicy.OFFICIAL_PACKAGE
import com.med.sleepmanager.integration.TailscaleTargetPolicy.TAILDNS_PACKAGE
import com.med.sleepmanager.integration.connector.RaOfflineProxyConnector
import com.med.sleepmanager.integration.connector.SyncthingConnector
import com.med.sleepmanager.integration.connector.TailscaleConnector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UninstalledAppRestoresTest {
    private val context = FakeContext()

    private fun isKept(connectorId: String, token: String?, vararg installed: String): Boolean {
        SleepCycleStore.recordConnectorChange(context, connectorId, token)
        UninstalledAppRestores.forget(context, "Wake") { it in installed }
        return SleepCycleStore.hasConnectorChange(context, connectorId)
    }

    @Test
    fun tailscaleIsJudgedByTheClientInItsToken() {
        listOf("restore", "verify_disconnect").forEach { state ->
            assertTrue(isKept(TailscaleConnector.id, "$state:$TAILDNS_PACKAGE", TAILDNS_PACKAGE))
            assertFalse(isKept(TailscaleConnector.id, "$state:$TAILDNS_PACKAGE", OFFICIAL_PACKAGE))
            assertTrue(isKept(TailscaleConnector.id, "$state:$OFFICIAL_PACKAGE", OFFICIAL_PACKAGE))
            assertFalse(isKept(TailscaleConnector.id, "$state:$OFFICIAL_PACKAGE", TAILDNS_PACKAGE))
            // Saved before tokens named a client: always the official one.
            assertTrue(isKept(TailscaleConnector.id, state, OFFICIAL_PACKAGE))
            assertFalse(isKept(TailscaleConnector.id, state, TAILDNS_PACKAGE))
        }
        assertTrue(
            isKept(TailscaleConnector.id, "disconnect_again:$TAILDNS_PACKAGE", TAILDNS_PACKAGE)
        )
        assertFalse(
            isKept(TailscaleConnector.id, "disconnect_again:$OFFICIAL_PACKAGE", TAILDNS_PACKAGE)
        )
        assertEquals("Wake → Tailscale is no longer installed", DiagnosticsStateStore.lastEvent(context))
    }

    @Test
    fun aRecordThatCannotBeReadIsKept() {
        assertTrue(isKept(TailscaleConnector.id, null))
        assertTrue(isKept(TailscaleConnector.id, "restore:com.example.other"))
        assertTrue(isKept(TailscaleConnector.id, "something else"))
        assertTrue(isKept(SyncthingConnector.id, null))
    }

    @Test
    fun theOtherAppsAreJudgedByTheirOwnPackage() {
        val fork = "com.github.catfriend1.syncthingfork"
        assertTrue(isKept(SyncthingConnector.id, "confirmed:$fork", fork))
        assertFalse(isKept(SyncthingConnector.id, "unverified:$fork"))
        assertTrue(
            isKept(
                RaOfflineProxyConnector.id,
                RaOfflineProxyConnector.TOKEN_RESTART,
                RaOfflineProxyController.PACKAGE
            )
        )
        assertFalse(isKept(RaOfflineProxyConnector.id, RaOfflineProxyConnector.TOKEN_RESTART))
    }
}
