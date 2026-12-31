package com.med.sleepmanager.ui.screens

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.RaOfflineProxyController
import com.med.sleepmanager.integration.SlotController
import com.med.sleepmanager.integration.SyncthingController
import com.med.sleepmanager.integration.TailscaleController
import com.med.sleepmanager.integration.raofflineproxy.RaOfflineProxyStatus
import com.med.sleepmanager.rules.AppCard
import com.med.sleepmanager.rules.AppCardAction
import com.med.sleepmanager.rules.AppCardRules
import com.med.sleepmanager.rules.AppCardText
import com.med.sleepmanager.rules.LiveState
import com.med.sleepmanager.rules.LiveStateRules
import com.med.sleepmanager.ui.components.CardShape
import com.med.sleepmanager.ui.components.OnProblemColor
import com.med.sleepmanager.ui.components.ProblemColor
import com.med.sleepmanager.ui.components.QuietButton
import com.med.sleepmanager.ui.components.Segment
import com.med.sleepmanager.ui.components.SegmentedSelector
import com.med.sleepmanager.ui.components.SettingsCard
import com.med.sleepmanager.ui.components.SmallButton
import com.med.sleepmanager.ui.components.TitleWithStatus
import com.med.sleepmanager.ui.components.problemButtonColors
import com.med.sleepmanager.ui.components.status
import com.med.sleepmanager.ui.controller.ControllerHint
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.hintWhileFocused
import com.med.sleepmanager.ui.controller.readable
import com.med.sleepmanager.ui.feedbackChange
import com.med.sleepmanager.ui.state.HomeEnvironment

/** Sync apps have their own section; everything else is an integration. */
internal enum class IntegrationKind { SAVE_SYNC, OTHER }

/**
 * Installed VPN client name for the package that [TailscaleController.open]
 * would start, falling back to the shared support wording when unavailable.
 */
internal fun tailscaleIntegrationLabel(
    environment: HomeEnvironment,
    fallback: String
): String =
    environment.tailscaleDisplayName?.trim()?.takeIf { it.isNotEmpty() } ?: fallback

@Composable
internal fun tailscaleIntegrationName(environment: HomeEnvironment): String =
    tailscaleIntegrationLabel(environment, stringResource(R.string.integration_tailscale))

/** Names every supported app below the installed one, unless the title already does. */
internal fun supportCaption(title: String, supported: String): String? =
    supported.takeUnless { it == title }

private class AppRow(
    val kind: IntegrationKind,
    val installed: Boolean,
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int,
    val displayTitle: String? = null,
    @param:StringRes val supported: Int? = null,
    val managed: Boolean,
    val card: AppCard,
    val state: LiveState?,
    val onManagedChange: (Boolean) -> Unit,
    val onOpen: () -> Unit
)

/** One card per installed app. Apps that are not installed are only named when there is none. */
@Composable
internal fun IntegrationsCard(
    kinds: Set<IntegrationKind>,
    environment: HomeEnvironment,
    managerEnabled: Boolean,
    manageSyncthing: Boolean,
    manageTailscale: Boolean,
    manageRaOfflineProxy: Boolean,
    waitForSlot: Boolean,
    syncthingState: SyncthingController.RuntimeState?,
    tailscaleConnected: Boolean?,
    raOfflineProxyStatus: RaOfflineProxyStatus?,
    raOfflineProxyStatusProbeComplete: Boolean,
    context: Context,
    onServiceRefreshRequested: () -> Unit,
    onManageSyncthingChange: (Boolean) -> Unit,
    onManageTailscaleChange: (Boolean) -> Unit,
    onManageRaOfflineProxyChange: (Boolean) -> Unit,
    onWaitForSlotChange: (Boolean) -> Unit,
    onOpenRaOfflineProxySettingsRequested: () -> Unit,
    onRequestRaOfflineProxyControlPermissionRequested: () -> Unit,
    onRestoreSyncthingRequested: () -> Unit,
    onSelectSyncthing: (SyncthingController.Target) -> Unit
) {
    val env = environment
    val apps = listOf(
        AppRow(
            kind = IntegrationKind.SAVE_SYNC,
            installed = env.selectedSyncthingTarget != null,
            icon = R.drawable.ic_syncthing,
            title = R.string.home_syncthing_fork,
            managed = manageSyncthing,
            card = AppCardRules.syncthing(manageSyncthing),
            state = LiveStateRules.syncthing(syncthingState),
            onManagedChange = {
                onManageSyncthingChange(it)
                if (!it && managerEnabled) {
                    onRestoreSyncthingRequested()
                    SleepCycleStore.completeIfRestored(context)
                }
            },
            onOpen = { SyncthingController.open(context) }
        ),
        AppRow(
            kind = IntegrationKind.OTHER,
            installed = env.slotAvailable,
            icon = R.drawable.ic_gamepad,
            title = R.string.integration_slot,
            managed = waitForSlot,
            card = AppCardRules.slot(waitForSlot),
            state = null,
            onManagedChange = onWaitForSlotChange,
            onOpen = { SlotController.open(context) }
        ),
        AppRow(
            kind = IntegrationKind.OTHER,
            installed = env.tailscaleInstalled,
            icon = R.drawable.ic_tailscale,
            title = R.string.integration_tailscale,
            displayTitle = env.tailscaleDisplayName?.trim()?.takeIf { it.isNotEmpty() },
            supported = R.string.integration_tailscale,
            managed = manageTailscale,
            card = AppCardRules.given(
                AppCardRules.tailscale(manageTailscale),
                LiveStateRules.tailscale(tailscaleConnected)
            ),
            state = LiveStateRules.tailscale(tailscaleConnected),
            onManagedChange = onManageTailscaleChange,
            onOpen = { TailscaleController.open(context) }
        ),
        AppRow(
            kind = IntegrationKind.OTHER,
            installed = env.raOfflineProxyInstalled,
            icon = R.drawable.ic_raofflineproxy_mono,
            title = R.string.integration_raofflineproxy,
            managed = manageRaOfflineProxy,
            card = AppCardRules.given(
                AppCardRules.raOfflineProxy(
                    managed = manageRaOfflineProxy,
                    providerAvailable = env.raOfflineProxyProviderAvailable,
                    controlPermission = env.raOfflineProxyControlPermission,
                    permissionCanBeAsked = env.raOfflineProxyRuntimePermissionSupported,
                    batteryUnrestricted = env.raOfflineProxyBatteryUnrestricted,
                    status = raOfflineProxyStatus,
                    probeComplete = raOfflineProxyStatusProbeComplete
                ),
                LiveStateRules.raOfflineProxy(raOfflineProxyStatus)
            ),
            state = LiveStateRules.raOfflineProxy(raOfflineProxyStatus),
            onManagedChange = {
                onManageRaOfflineProxyChange(it)
                if (it && managerEnabled) onServiceRefreshRequested()
            },
            onOpen = { RaOfflineProxyController.open(context) }
        )
    ).filter { it.kind in kinds }
    val installed = apps.filter { it.installed }
    val cardFocus = remember { List(apps.size) { FocusRequester() } }
    fun choosesBuild(app: AppRow) =
        app.title == R.string.home_syncthing_fork && env.syncthingTargets.size > 1

    Column(
        modifier = Modifier.fillMaxWidth().testTag("app_integrations_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (installed.isEmpty()) {
            // slot. is named only once a version that can be waited for is installed.
            NoAppCard(apps.filter { it.title != R.string.integration_slot })
        }
        installed.forEachIndexed { index, app ->
            // Going up from a button leads to the card above, like going down does.
            val above = index - 1
            AppCardView(
                app = app,
                cardFocus = cardFocus[index],
                focusAbove = cardFocus.getOrNull(above)?.takeUnless { choosesBuild(installed[above]) },
                onAction = { action ->
                    when (action) {
                        AppCardAction.OPEN -> app.onOpen()
                        AppCardAction.ALLOW_CONTROL ->
                            onRequestRaOfflineProxyControlPermissionRequested()
                        AppCardAction.ALLOW_BATTERY -> onOpenRaOfflineProxySettingsRequested()
                    }
                }
            )
            if (choosesBuild(app)) {
                SyncthingChoice(
                    targets = env.syncthingTargets,
                    selected = env.selectedSyncthingTarget,
                    onSelect = onSelectSyncthing
                )
            }
        }
    }
}

/** The old and the new Syncthing-Fork can both be there while someone moves to the new one. */
@Composable
private fun SyncthingChoice(
    targets: List<SyncthingController.Target>,
    selected: SyncthingController.Target?,
    onSelect: (SyncthingController.Target) -> Unit
) {
    SettingsCard(Modifier.testTag("syncthing_choice")) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                stringResource(R.string.syncthing_choice),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                stringResource(R.string.syncthing_choice_description),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SegmentedSelector(
                segments = targets.map { Segment(it.packageName, it.displayName, "syncthing_${it.packageName}") },
                selected = selected?.packageName,
                onSelect = { name -> targets.firstOrNull { it.packageName == name }?.let(onSelect) },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }
}

private val AppCardShape = CardShape

/**
 * The whole card is the switch, for a finger and for A. "Open" is next to it,
 * not inside it, and the D-pad reaches it with right.
 */
@Composable
private fun AppCardView(
    app: AppRow,
    cardFocus: FocusRequester,
    focusAbove: FocusRequester?,
    onAction: (AppCardAction) -> Unit
) {
    val card = app.card
    val title = app.displayTitle ?: stringResource(app.title)
    val content = if (card.problem) OnProblemColor else MaterialTheme.colorScheme.onSurface
    val quiet = if (card.problem) OnProblemColor else MaterialTheme.colorScheme.onSurfaceVariant
    val buttonFocus = remember { FocusRequester() }
    val hasButton = !card.problem || card.action != null
    val switchUsable = card.switchShown && card.switchEnabled
    val toggleDescription = stringResource(R.string.toggle_content_description, title)
    val buttonModifier =
        Modifier
            .focusRequester(buttonFocus)
            .then(if (switchUsable) Modifier else Modifier.focusRequester(cardFocus))
            .focusProperties {
                if (switchUsable) left = cardFocus
                if (focusAbove != null) up = focusAbove
            }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_card_${title.lowercase()}")
            .then(
                if (hasButton || card.switchShown) {
                    Modifier
                } else {
                    Modifier.focusRequester(cardFocus).readable(AppCardShape)
                }
            )
            .clip(AppCardShape)
            .background(
                if (card.problem) ProblemColor else MaterialTheme.colorScheme.surfaceContainer
            )
    ) {
        if (card.switchShown) {
            Box(
                Modifier
                    .matchParentSize()
                    .then(if (switchUsable) Modifier.focusRequester(cardFocus) else Modifier)
                    .focusProperties { if (hasButton) right = buttonFocus }
                    .focusRing(AppCardShape)
                    .hintWhileFocused(
                        if (app.managed) ControllerHint.TURN_OFF else ControllerHint.TURN_ON
                    )
                    .clip(AppCardShape)
                    .toggleable(
                        value = app.managed,
                        enabled = card.switchEnabled,
                        role = Role.Switch,
                        onValueChange = feedbackChange(app.onManagedChange)
                    )
                    .semantics { contentDescription = toggleDescription }
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 18.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                painterResource(if (card.problem) R.drawable.ic_attention else app.icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = if (card.problem) content else MaterialTheme.colorScheme.primary
            )
            Column(Modifier.weight(1f)) {
                // On a problem card, only the problem matters.
                TitleWithStatus(app.state.takeUnless { card.problem }.status()) {
                    Text(
                        title,
                        modifier = Modifier.testTag("integration_title_$title"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = content
                    )
                }
                app.supported?.let { supportCaption(title, stringResource(it)) }?.let { caption ->
                    Text(
                        caption,
                        modifier = Modifier.testTag("integration_supported_apps"),
                        style = MaterialTheme.typography.labelLarge,
                        color = quiet
                    )
                }
                Text(
                    stringResource(card.text.label),
                    style = MaterialTheme.typography.labelLarge,
                    color = quiet
                )
            }
            val action = card.action
            if (action != null) {
                SmallButton(
                    stringResource(
                        if (action == AppCardAction.OPEN) R.string.open else R.string.app_card_allow
                    ),
                    onClick = { onAction(action) },
                    modifier = buttonModifier,
                    colors = problemButtonColors()
                )
            } else if (hasButton) {
                val openDescription = stringResource(R.string.open_app, title)
                QuietButton(
                    stringResource(R.string.open),
                    onClick = app.onOpen,
                    modifier = buttonModifier.semantics { contentDescription = openDescription }
                )
            }
            if (card.switchShown) {
                // The card behind reacts; this only shows the state.
                Switch(
                    checked = app.managed,
                    onCheckedChange = null,
                    enabled = card.switchEnabled
                )
            }
        }
    }
}

@Composable
private fun NoAppCard(apps: List<AppRow>) {
    SettingsCard(Modifier.readable(AppCardShape).testTag("no_supported_app")) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                stringResource(R.string.no_supported_app),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(R.string.no_supported_app_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            apps.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    pair.forEach { app ->
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                painterResource(app.icon),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                stringResource(app.title),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
    }
}

private val AppCardText.label: Int
    @StringRes get() =
        when (this) {
            AppCardText.LEFT_ALONE -> R.string.app_card_left_alone
            AppCardText.CHECKING -> R.string.checking
            AppCardText.WAITED_FOR -> R.string.app_card_waited_for
            AppCardText.NOT_WAITED_FOR -> R.string.app_card_not_waited_for
            AppCardText.DISCONNECTED -> R.string.app_card_disconnected
            AppCardText.STOPPED -> R.string.app_card_stopped
            AppCardText.STOPPED_AFTER_QUEUE -> R.string.app_card_stopped_after_queue
            AppCardText.STOPPED_BY_BROADCAST -> R.string.app_card_stopped_by_broadcast
            AppCardText.ALREADY_DISCONNECTED -> R.string.app_card_already_disconnected
            AppCardText.ALREADY_STOPPED -> R.string.app_card_already_stopped
            AppCardText.PROXY_TOO_OLD -> R.string.app_card_proxy_too_old
            AppCardText.PROXY_PERMISSION -> R.string.app_card_proxy_permission
            AppCardText.PROXY_PERMISSION_REINSTALL -> R.string.app_card_proxy_reinstall
            AppCardText.PROXY_BATTERY -> R.string.app_card_proxy_battery
            AppCardText.PROXY_NO_ANSWER -> R.string.app_card_proxy_no_answer
            AppCardText.PROXY_UNSUPPORTED -> R.string.app_card_proxy_unsupported
        }
