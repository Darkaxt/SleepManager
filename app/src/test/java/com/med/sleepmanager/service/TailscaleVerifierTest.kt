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
        var reachable = true
        val sent = mutableListOf<String>()

        override fun isConnected() = owner != null
        override fun nextDisconnectCandidate(attemptedPackage: String) =
            TailscaleTargetPolicy.nextDisconnectCandidate(
                setOf(OFFICIAL_PACKAGE, TAILDNS_PACKAGE),
                attemptedPackage
            )

        override fun sendDisconnect(packageName: String): Boolean {
            if (!reachable) return false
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

    private var verifier = newVerifier()

    private fun newVerifier() =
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

    /** The process dies without a word; the next one finds only the saved record. */
    private fun restart() {
        scheduled.clear()
        verifier = newVerifier()
    }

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

    /** The second DISCONNECT is out and nothing has been checked yet. */
    private fun restartWhileDisconnectingAgain(client: String) {
        clients.obeysDisconnect = false
        clients.owner = client
        begin()
        record(TailscaleTransactionToken.restore(client))
        sleepAgain()
        clients.sent.clear()

        restart()

        assertTrue(verifier.isSleepVerificationPending())
        assertEquals(client, TailscaleTransactionToken.restoreTarget(token()))
        verifier.scheduleSleepVerification(resetAttempts = true)
    }

    @Test
    fun aRestartBeforeTheFirstCheck_stillWaitsForTheDisconnect() {
        listOf(TAILDNS_PACKAGE, OFFICIAL_PACKAGE).forEach { client ->
            sleepFinished = 0
            restartWhileDisconnectingAgain(client)

            repeat(3) { scheduled.removeFirst().run() }
            assertEquals(0, sleepFinished)
            assertTrue(verifier.isSleepVerificationPending())

            clients.owner = null
            runScheduled()
            assertEquals(1, sleepFinished)
            assertEquals(TailscaleTransactionToken.restore(client), token())
            assertTrue(clients.sent.isEmpty())
        }
    }

    @Test
    fun aRestart_givesUpAfterAllChecksAndKeepsTheClient() {
        listOf(TAILDNS_PACKAGE, OFFICIAL_PACKAGE).forEach { client ->
            sleepFinished = 0
            restartWhileDisconnectingAgain(client)
            runScheduled()

            assertEquals(1, sleepFinished)
            assertEquals(TailscaleTransactionToken.restore(client), token())
            assertFalse(verifier.isSleepVerificationPending())
            assertTrue(clients.sent.isEmpty())
        }
    }

    @Test
    fun aWakeAfterTheRestart_settlesTheDisconnectAndThenReconnects() {
        listOf(TAILDNS_PACKAGE, OFFICIAL_PACKAGE).forEach { client ->
            restartWhileDisconnectingAgain(client)
            awake = true
            verifier.prepareForWake()
            clients.owner = null
            runScheduled()

            assertTrue(verifier.consumeWakeRestoreNeeded())
            assertEquals(TailscaleTransactionToken.restore(client), token())

            verifier.scheduleWakeVerification()
            clients.owner = client
            runScheduled()
            assertNull(token())
            awake = false
        }
    }

    @Test
    fun anOrderlyStopKeepsThePhase_aCancelEndsIt() {
        restartWhileDisconnectingAgain(TAILDNS_PACKAGE)
        verifier.stop()
        assertTrue(scheduled.isEmpty())
        assertTrue(newVerifier().isSleepVerificationPending())

        verifier.cancel()
        assertFalse(verifier.isSleepVerificationPending())
        assertEquals(TailscaleTransactionToken.restore(TAILDNS_PACKAGE), token())
    }

    @Test
    fun aDisconnectThatCannotBeSent_leavesThePlainRestore() {
        begin()
        record(TailscaleTransactionToken.restore(TAILDNS_PACKAGE))
        clients.reachable = false

        assertFalse(verifier.disconnectAgain())

        assertFalse(verifier.isSleepVerificationPending())
        assertEquals(TailscaleTransactionToken.restore(TAILDNS_PACKAGE), token())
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
