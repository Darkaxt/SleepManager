package com.med.sleepmanager.rules

import com.med.sleepmanager.integration.raofflineproxy.RaOfflineProxyQueueState
import com.med.sleepmanager.integration.raofflineproxy.RaOfflineProxyQueueStatus
import com.med.sleepmanager.integration.raofflineproxy.RaOfflineProxyStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCardRulesTest {
    @Test
    fun anAppThatIsNotManagedIsLeftAlone() {
        val cards = listOf(
            AppCardRules.tailscale(false),
            AppCardRules.syncthing(false),
            proxy(managed = false)
        )

        cards.forEach { assertEquals(AppCard(AppCardText.LEFT_ALONE), it) }
    }

    @Test
    fun aManagedAppSaysWhatSleepDoesToIt() {
        assertEquals(AppCardText.DISCONNECTED, AppCardRules.tailscale(true).text)
        assertEquals(AppCardText.STOPPED_BY_BROADCAST, AppCardRules.syncthing(true).text)
        assertEquals(AppCardText.STOPPED, proxy(managed = true).text)
    }

    @Test
    fun aProblemCanBeSwitchedOffButNotOn() {
        assertFalse(proxy(managed = false, permission = false).switchShown)
        val managed = proxy(managed = true, permission = false)
        assertTrue(managed.switchShown && managed.switchEnabled)
    }

    @Test
    fun nothingCanBeTurnedOnBeforeTheAppAnswered() {
        val proxy = proxy(managed = false, status = null, probeComplete = false)

        assertEquals(AppCardText.CHECKING, proxy.text)
        assertFalse(proxy.problem || proxy.switchEnabled)
    }

    @Test
    fun proxyOffersTheRightPermission() {
        assertEquals(AppCardAction.ALLOW_CONTROL, proxy(false, permission = false).action)
        assertEquals(
            AppCard(AppCardText.PROXY_PERMISSION_REINSTALL, problem = true, switchShown = false),
            proxy(false, permission = false, canAsk = false)
        )
        assertEquals(AppCardAction.ALLOW_BATTERY, proxy(false, battery = false).action)
    }

    @Test
    fun proxyThatCannotBeUsedSaysWhy() {
        assertEquals(AppCardText.PROXY_TOO_OLD, proxy(false, provider = false).text)
        assertEquals(AppCardText.PROXY_NO_ANSWER, proxy(false, status = null).text)
        assertEquals(AppCardText.PROXY_UNSUPPORTED, proxy(false, status = status(version = 99)).text)
    }

    @Test
    fun proxyFinishesItsQueueFirst() {
        listOf(RaOfflineProxyQueueState.CACHING, RaOfflineProxyQueueState.WAITING).forEach {
            assertEquals(
                AppCardText.STOPPED_AFTER_QUEUE,
                proxy(true, status = status(queue = it)).text
            )
        }
    }

    private fun proxy(
        managed: Boolean,
        provider: Boolean = true,
        permission: Boolean = true,
        canAsk: Boolean = true,
        battery: Boolean = true,
        status: RaOfflineProxyStatus? = status(),
        probeComplete: Boolean = true
    ) = AppCardRules.raOfflineProxy(
        managed, provider, permission, canAsk, battery, status, probeComplete
    )

    private fun status(
        version: Int = 3,
        queue: RaOfflineProxyQueueState = RaOfflineProxyQueueState.IDLE
    ) = RaOfflineProxyStatus(
        version = version,
        running = true,
        shouldBeRunning = true,
        online = true,
        queue = RaOfflineProxyQueueStatus(count = 0, state = queue, nextWindowAt = null)
    )

    @Test fun anAppThatIsAlreadyOffIsNotPromisedToComeBack() {
        assertEquals(
            AppCardText.ALREADY_DISCONNECTED,
            AppCardRules.given(AppCardRules.tailscale(true), LiveState.NOT_CONNECTED).text
        )
        assertEquals(
            AppCardText.DISCONNECTED,
            AppCardRules.given(AppCardRules.tailscale(true), LiveState.CONNECTED).text
        )
    }

    @Test fun anUnknownStateOrAnOptionThatIsOffKeepsItsText() {
        assertEquals(
            AppCardText.DISCONNECTED,
            AppCardRules.given(AppCardRules.tailscale(true), null).text
        )
        assertEquals(
            AppCardText.LEFT_ALONE,
            AppCardRules.given(AppCardRules.tailscale(false), LiveState.NOT_CONNECTED).text
        )
    }

    @Test
    fun slotCanOnlyBeWaitedForOrNot() {
        assertEquals(AppCard(AppCardText.WAITED_FOR), AppCardRules.slot(true))
        assertEquals(AppCard(AppCardText.NOT_WAITED_FOR), AppCardRules.slot(false))
    }
}
