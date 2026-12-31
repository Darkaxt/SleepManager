package com.med.sleepmanager.rules

import com.med.sleepmanager.integration.raofflineproxy.RaOfflineProxyQueueState
import com.med.sleepmanager.integration.raofflineproxy.RaOfflineProxyStatus

/** The one sentence on the card of an app: what sleep does to it, or what is missing. */
enum class AppCardText {
    LEFT_ALONE,
    CHECKING,
    WAITED_FOR,
    NOT_WAITED_FOR,
    DISCONNECTED,
    STOPPED,
    STOPPED_AFTER_QUEUE,
    STOPPED_BY_BROADCAST,
    ALREADY_DISCONNECTED,
    ALREADY_STOPPED,
    PROXY_TOO_OLD,
    PROXY_PERMISSION,
    PROXY_PERMISSION_REINSTALL,
    PROXY_BATTERY,
    PROXY_NO_ANSWER,
    PROXY_UNSUPPORTED
}

/** What the button of a card that needs attention does. */
enum class AppCardAction { OPEN, ALLOW_CONTROL, ALLOW_BATTERY }

data class AppCard(
    val text: AppCardText,
    val problem: Boolean = false,
    val action: AppCardAction? = null,
    val switchShown: Boolean = true,
    val switchEnabled: Boolean = true
)

/** Decides what the card of each app says. The app is always installed here. */
object AppCardRules {
    /** slot. itself is never touched: sleep only waits for it, or not. */
    fun slot(waited: Boolean) =
        AppCard(if (waited) AppCardText.WAITED_FOR else AppCardText.NOT_WAITED_FOR)

    fun tailscale(managed: Boolean) = usable(managed, AppCardText.DISCONNECTED)

    /** Nothing tells whether Syncthing accepts broadcasts, so the card says it is needed. */
    fun syncthing(managed: Boolean) = usable(managed, AppCardText.STOPPED_BY_BROADCAST)

    fun raOfflineProxy(
        managed: Boolean,
        providerAvailable: Boolean,
        controlPermission: Boolean,
        permissionCanBeAsked: Boolean,
        batteryUnrestricted: Boolean,
        status: RaOfflineProxyStatus?,
        probeComplete: Boolean
    ): AppCard =
        when {
            !providerAvailable -> problem(AppCardText.PROXY_TOO_OLD, managed)
            !controlPermission ->
                if (permissionCanBeAsked) {
                    problem(AppCardText.PROXY_PERMISSION, managed, AppCardAction.ALLOW_CONTROL)
                } else {
                    problem(AppCardText.PROXY_PERMISSION_REINSTALL, managed)
                }
            !batteryUnrestricted ->
                problem(AppCardText.PROXY_BATTERY, managed, AppCardAction.ALLOW_BATTERY)
            status == null ->
                if (probeComplete) {
                    problem(AppCardText.PROXY_NO_ANSWER, managed, AppCardAction.OPEN)
                } else {
                    AppCard(AppCardText.CHECKING, switchEnabled = managed)
                }
            !RaOfflineProxyPolicy.isSupportedApiVersion(status.version) ->
                problem(AppCardText.PROXY_UNSUPPORTED, managed)
            status.queue.state == RaOfflineProxyQueueState.CACHING ||
                status.queue.state == RaOfflineProxyQueueState.WAITING ->
                usable(managed, AppCardText.STOPPED_AFTER_QUEUE)
            else -> usable(managed, AppCardText.STOPPED)
        }

    /** Sleep changes nothing to an app that is already off, and waking does not start it. */
    internal fun given(card: AppCard, state: LiveState?): AppCard =
        when {
            card.text == AppCardText.DISCONNECTED && state == LiveState.NOT_CONNECTED ->
                card.copy(text = AppCardText.ALREADY_DISCONNECTED)
            card.text == AppCardText.STOPPED && state == LiveState.STOPPED ->
                card.copy(text = AppCardText.ALREADY_STOPPED)
            else -> card
        }

    private fun usable(managed: Boolean, whenManaged: AppCardText) =
        AppCard(if (managed) whenManaged else AppCardText.LEFT_ALONE)

    /** An app that cannot be controlled can still be switched off, never on. */
    private fun problem(text: AppCardText, managed: Boolean, action: AppCardAction? = null) =
        AppCard(text, problem = true, action = action, switchShown = managed)
}
