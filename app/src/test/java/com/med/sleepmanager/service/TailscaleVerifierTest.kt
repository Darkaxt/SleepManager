package com.med.sleepmanager.service

import com.med.sleepmanager.FakeContext
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.TailscaleTargetPolicy
import com.med.sleepmanager.integration.TailscaleTargetPolicy.OFFICIAL_PACKAGE
import com.med.sleepmanager.integration.TailscaleTargetPolicy.TAILDNS_PACKAGE
import com.med.sleepmanager.integration.TailscaleTransactionToken
import com.med.sleepmanager.integration.connector.SyncthingConnector
import com.med.sleepmanager.integration.connector.TailscaleConnector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TailscaleVerifierTest {
    private val context = FakeContext()
    private val scheduled = ArrayDeque<Runnable>()
    private var awake = false
    private var sleepFinished = 0
    private var wakeFinished = 0
    private var exhausted = 0

    /** Both clients are installed; [owner] is the one whose tunnel is up. */
    private inner class Clients : TailscaleClients {
        var owner: String? = null
        var obeysDisconnect = true
        val sent = mutableListOf<String>()

        override fun isConnected() = owner != null
        override fun nextDisconnectCandidate(attemptedPackage: String) =
            TailscaleTargetPolicy.nextDisconnectCandidate(
                setOf(OFFICIAL_PACKAGE, TAILDNS_PACKAGE),
                attemptedPackage
            )

        override fun sendDisconnect(packageName: String): Boolean {
            sent += "disconnect $packageName"
            if (obeysDisconnect && owner == packageName) owner = null
            return true
        }

        override fun sendConnect(packageName: String): Boolean {
            sent += "connect $packageName"
            return true
        }
    }

    private val clients = Clients()

    private val verifier =
        TailscaleVerifier(
            context = context,
            clients = clients,
            schedule = { task, _ -> scheduled.addLast(task) },
            unschedule = { task -> scheduled.removeAll { it === task } },
            acquireWakeLock = {},
            releaseWakeLock = {},
            isDisableRestoreRequested = { false },
            isRealWake = { awake },
            onSleepVerificationFinished = { sleepFinished++ },
            onWakeReconnectVerified = { wakeFinished++ },
            onWakeRetriesExhausted = { exhausted++ }
        )

    private fun runScheduled() {
        while (true) (scheduled.removeFirstOrNull() ?: return).run()
    }

    private fun begin() =
        SleepCycleStore.begin(
            context = context,
            helperExpected = false,
            wifiManaged = true,
            bluetoothManaged = false
        )

    private fun record(token: String) =
        SleepCycleStore.recordConnectorChange(context, TailscaleConnector.id, token)

    private fun token() =
        SleepCycleStore.connectorChange(context, TailscaleConnector.id)?.restoreToken

    /** What the service does with a client that the previous wake left unfinished. */
    private fun sleepAgain() {
        awake = false
        verifier.cancel()
        begin()
        assertTrue(verifier.hasUnfinishedClient())
        assertTrue(verifier.disconnectAgain())
        if (verifier.isSleepVerificationPending()) {
            verifier.scheduleSleepVerification(resetAttempts = true)
        }
    }

    @Test
    fun aReconnectStillBeingVerified_isUndoneAndRepeatedOnTheNextWake() {
        listOf(TAILDNS_PACKAGE, OFFICIAL_PACKAGE).forEach { client ->
            clients.sent.clear()
            begin()
            record(TailscaleTransactionToken.restore(client))
            awake = true
            verifier.scheduleWakeVerification()

            // The tunnel is up, but its check has not run yet.
            clients.owner = client
            sleepAgain()
            runScheduled()

            assertNull(clients.owner)
            assertEquals(listOf("disconnect $client"), clients.sent)
            assertEquals(TailscaleTransactionToken.restore(client), token())
            assertFalse(verifier.isSleepVerificationPending())

            awake = true
            verifier.scheduleWakeVerification()
            clients.owner = client
            runScheduled()
            assertNull(token())
        }
        assertEquals(2, sleepFinished)
        assertEquals(2, wakeFinished)
    }

    @Test
    fun aClientThatStaysConnected_keepsItsRestoreAndNoOtherIsTouched() {
        begin()
        record(TailscaleTransactionToken.restore(TAILDNS_PACKAGE))
        clients.owner = TAILDNS_PACKAGE
        clients.obeysDisconnect = false

        sleepAgain()
        runScheduled()

        assertEquals(listOf("disconnect $TAILDNS_PACKAGE"), clients.sent)
        assertEquals(TailscaleTransactionToken.restore(TAILDNS_PACKAGE), token())
        assertEquals(1, sleepFinished)
        assertFalse(verifier.isSleepVerificationPending())
    }

    @Test
    fun aDisconnectThatWasNotSettled_staysWithItsClient() {
        begin()
        record(TailscaleTransactionToken.disconnectVerification(TAILDNS_PACKAGE))
        clients.owner = TAILDNS_PACKAGE

        sleepAgain()
        runScheduled()

        assertEquals(TailscaleTransactionToken.restore(TAILDNS_PACKAGE), token())
    }

    /**
     * TailDNS is back while Syncthing is still pending: the next sleep
     * disconnects TailDNS again as a fresh change, next to Syncthing's record.
     */
    @Test
    fun aClientBackBeforeSyncthing_isDisconnectedAndReconnectedAgain() {
        val syncthing = "confirmed:com.github.catfriend1.syncthingfork"
        begin()
        SleepCycleStore.recordConnectorChange(context, SyncthingConnector.id, syncthing)
        record(TailscaleTransactionToken.restore(TAILDNS_PACKAGE))
        awake = true
        verifier.scheduleWakeVerification()
        clients.owner = TAILDNS_PACKAGE
        runScheduled()
        assertNull(token())
        assertFalse(SleepCycleStore.completeIfRestored(context))

        awake = false
        verifier.cancel()
        begin()
        assertFalse(verifier.hasUnfinishedClient())
        clients.sendDisconnect(TAILDNS_PACKAGE)
        record(TailscaleTransactionToken.disconnectVerification(TAILDNS_PACKAGE))
        verifier.scheduleSleepVerification(resetAttempts = true)
        runScheduled()

        assertEquals(TailscaleTransactionToken.restore(TAILDNS_PACKAGE), token())
        assertEquals(
            syncthing,
            SleepCycleStore.connectorChange(context, SyncthingConnector.id)?.restoreToken
        )

        awake = true
        verifier.scheduleWakeVerification()
        clients.owner = TAILDNS_PACKAGE
        runScheduled()
        assertNull(token())
    }

    @Test
    fun aReconnectCheckDuringTheNewSleep_changesNothing() {
        begin()
        record(TailscaleTransactionToken.restore(OFFICIAL_PACKAGE))
        verifier.scheduleWakeVerification()
        clients.owner = OFFICIAL_PACKAGE
        awake = false
        runScheduled()

        assertEquals(TailscaleTransactionToken.restore(OFFICIAL_PACKAGE), token())
        assertEquals(0, wakeFinished)
        assertEquals(0, exhausted)
    }

    @Test
    fun aFirstDisconnect_movesOnToTheClientThatOwnsTheTunnel() {
        begin()
        record(TailscaleTransactionToken.disconnectVerification(TAILDNS_PACKAGE))
        clients.owner = OFFICIAL_PACKAGE
        verifier.scheduleSleepVerification(resetAttempts = true)
        runScheduled()

        assertEquals(listOf("disconnect $OFFICIAL_PACKAGE"), clients.sent)
        assertEquals(TailscaleTransactionToken.restore(OFFICIAL_PACKAGE), token())
    }
}
