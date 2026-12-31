package com.med.sleepmanager.ui.screens

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.med.sleepmanager.R
import com.med.sleepmanager.data.BatterySleepStore
import com.med.sleepmanager.rules.BatteryPercentRules
import com.med.sleepmanager.rules.SleepReportRules
import com.med.sleepmanager.rules.WirelessSetupRules
import com.med.sleepmanager.ui.components.AttentionCard
import com.med.sleepmanager.ui.components.LinkRow
import com.med.sleepmanager.ui.components.MainButton
import com.med.sleepmanager.ui.components.OnProblemColor
import com.med.sleepmanager.ui.components.SettingsCard
import com.med.sleepmanager.ui.components.ToggleRow
import com.med.sleepmanager.ui.components.UpdateAvailableCard
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.onFocusEnter
import com.med.sleepmanager.ui.controller.returnTarget
import com.med.sleepmanager.ui.feedbackClick
import com.med.sleepmanager.ui.state.HomeEnvironment
import com.med.sleepmanager.ui.state.SleepManagerUiState
import com.med.sleepmanager.ui.state.UpdateFlow
import java.util.Date

/** How much room the page has; decides the arrangement, never the device model. */
internal enum class HomeLayout {
    /** Two cards side by side. */
    WIDE,

    /** One column with a short summary: square, 4:3 and small screens. */
    SHORT,

    /** One column with the full summary: vertical screens. */
    TALL
}

/** The app that kept the device awake, when the user can do something about it. */
@Immutable
internal data class SleepBlocker(
    val packageName: String,
    val name: String,
    val isSound: Boolean,
    /** The sound option is off and would probably solve it. */
    val pausingMayHelp: Boolean,
    val canClose: Boolean
)

/** Problems banner plus the gap below it. */
private val BannerHeight = 76.dp

internal val BlockedColor = Color(0xFFFFC98A)

/**
 * The result of the last sleep and the few options most people change.
 * Everything else lives on the Sleep page.
 */
@Composable
internal fun HomePage(
    uiState: SleepManagerUiState,
    environment: HomeEnvironment,
    lastSession: BatterySleepStore.SleepSession?,
    blocker: SleepBlocker?,
    batterySaverSupported: Boolean,
    problems: Int,
    layout: HomeLayout,
    availableHeight: Dp,
    onWirelessChange: (Boolean) -> Unit,
    onBatterySaverChange: (Boolean) -> Unit,
    onPauseGameChange: (Boolean) -> Unit,
    onOpenSleepOptions: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenDeviceCheck: () -> Unit,
    updateFlow: UpdateFlow,
    onOpenUrl: (String) -> Unit,
    onForgetPendingRestore: () -> Unit,
    onCloseBlocker: () -> Unit,
    onKeepBlocker: () -> Unit
) {
    val update = environment.availableUpdate
    val helperUpdate = environment.availableHelperUpdate
    val sleptBadly =
        lastSession?.deepSleepPercent?.let(SleepReportRules::sleptBadly) == true &&
            lastSession.keptAwakeBy != null

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        environment.restoreProblem?.let {
            PendingRestoreCard(problem = it, onForget = onForgetPendingRestore)
        }
        if (problems > 0) ProblemsBanner(problems, onOpenDeviceCheck)
        if (update != null || helperUpdate != null) {
            UpdateAvailableCard(
                update = update,
                helperUpdate = helperUpdate,
                flow = updateFlow,
                onOpenUrl = onOpenUrl
            )
        }

        // Fill the page only as far as the banners above leave room for it.
        val cardHeight =
            when {
                environment.restoreProblem != null || update != null || helperUpdate != null -> 0.dp
                problems > 0 -> availableHeight - BannerHeight
                else -> availableHeight
            }

        val options: @Composable (Modifier) -> Unit = { modifier ->
            if (blocker != null) {
                BlockerCard(blocker, onCloseBlocker, onKeepBlocker, modifier)
            } else {
                QuickOptions(
                    uiState = uiState,
                    environment = environment,
                    batterySaverSupported = batterySaverSupported,
                    onWirelessChange = onWirelessChange,
                    onBatterySaverChange = onBatterySaverChange,
                    onPauseGameChange = onPauseGameChange,
                    onOpenSleepOptions = onOpenSleepOptions,
                    fillHeight = layout == HomeLayout.WIDE,
                    modifier = modifier
                )
            }
        }

        when (layout) {
            HomeLayout.WIDE -> {
                val first = remember { FocusRequester() }
                Row(
                    modifier = Modifier
                        .onFocusEnter(setOf(FocusDirection.Down)) { first.requestFocus() }
                        .heightIn(min = cardHeight.coerceAtLeast(0.dp))
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LastSleepCard(
                        lastSession,
                        sleptBadly,
                        onOpenStats,
                        Modifier.focusRequester(first).width(290.dp).fillMaxHeight()
                    )
                    options(Modifier.weight(1f).fillMaxHeight())
                }
            }
            HomeLayout.SHORT -> {
                LastSleepBanner(lastSession, sleptBadly, onOpenStats)
                options(Modifier)
            }
            HomeLayout.TALL -> {
                LastSleepCard(
                    lastSession,
                    sleptBadly,
                    onOpenStats,
                    // Without a result there is nothing to fill a large card with.
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (lastSession?.shownDeepSleep == null) 0.dp else 300.dp)
                )
                options(Modifier)
            }
        }
    }
}

@Composable
private fun ProblemsBanner(problems: Int, onOpen: () -> Unit) {
    AttentionCard(
        title = pluralStringResource(R.plurals.home_problems, problems, problems),
        text = stringResource(R.string.home_problems_description),
        onClick = onOpen,
        modifier = Modifier.testTag("problems_banner"),
        returnKey = "problems"
    )
}

@Composable
private fun QuickOptions(
    uiState: SleepManagerUiState,
    environment: HomeEnvironment,
    batterySaverSupported: Boolean,
    onWirelessChange: (Boolean) -> Unit,
    onBatterySaverChange: (Boolean) -> Unit,
    onPauseGameChange: (Boolean) -> Unit,
    onOpenSleepOptions: () -> Unit,
    fillHeight: Boolean,
    modifier: Modifier
) {
    val wifi = uiState.manageWifiEnabled
    val bluetooth = uiState.manageBluetoothEnabled
    val first = remember { FocusRequester() }
    SettingsCard(
        modifier
            .onFocusEnter(setOf(FocusDirection.Right)) { first.requestFocus() }
            .testTag("quick_options")
    ) {
        Text(
            stringResource(R.string.home_when_screen_off),
            modifier = Modifier.padding(start = 18.dp, top = 14.dp, end = 18.dp, bottom = 4.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Column(
            modifier = Modifier
                .then(if (fillHeight) Modifier.weight(1f) else Modifier)
                .padding(bottom = 6.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            ToggleRow(
                title = stringResource(R.string.home_wireless),
                subtitle =
                    stringResource(
                        when {
                            wirelessSetupNeeded(uiState, environment) ||
                                (!environment.wifiControlReady && !environment.bluetoothControlReady) ->
                                R.string.home_wireless_needs_setup
                            wifi && !bluetooth -> R.string.home_wireless_wifi_only
                            bluetooth && !wifi -> R.string.home_wireless_bluetooth_only
                            else -> R.string.home_wireless_description
                        }
                    ),
                checked = wifi || bluetooth,
                onCheckedChange = onWirelessChange,
                modifier = Modifier.focusRequester(first).testTag("home_wireless"),
                icon = R.drawable.ic_wifi
            )
            if (batterySaverSupported) {
                ToggleRow(
                    title = stringResource(R.string.battery_saver),
                    subtitle = stringResource(R.string.home_battery_saver_short),
                    checked = uiState.manageBatterySaverEnabled,
                    onCheckedChange = onBatterySaverChange,
                    icon = R.drawable.ic_battery
                )
            }
            if (environment.directRadioAvailable) {
                ToggleRow(
                    title = stringResource(R.string.pause_game),
                    subtitle = stringResource(R.string.pause_game_short),
                    checked = uiState.pauseGameEnabled,
                    onCheckedChange = onPauseGameChange,
                    icon = R.drawable.ic_pause
                )
            }
            LinkRow(
                title = stringResource(R.string.home_all_options),
                subtitle = null,
                onClick = onOpenSleepOptions,
                modifier = Modifier.testTag("all_sleep_options"),
                emphasized = true
            )
        }
    }
}

@Composable
private fun BlockerCard(
    blocker: SleepBlocker,
    onClose: () -> Unit,
    onKeep: () -> Unit,
    modifier: Modifier
) {
    val first = remember { FocusRequester() }
    SettingsCard(
        modifier
            .onFocusEnter(setOf(FocusDirection.Right)) { first.requestFocus() }
            .testTag("blocker_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(
                        if (blocker.isSound) R.string.blocked_sound_title else R.string.blocked_work_title
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    stringResource(
                        when {
                            blocker.pausingMayHelp -> R.string.blocked_sound_pause_text
                            blocker.isSound -> R.string.blocked_sound_text
                            else -> R.string.blocked_work_text
                        },
                        blocker.name
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!blocker.pausingMayHelp && blocker.canClose) {
                    Text(
                        stringResource(R.string.blocked_unsaved_warning),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Column {
                MainButton(
                    text = stringResource(R.string.blocked_keep),
                    onClick = onKeep,
                    modifier = Modifier.focusRequester(first).testTag("blocker_keep"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                if (blocker.pausingMayHelp || blocker.canClose) {
                    MainButton(
                        text =
                            if (blocker.pausingMayHelp) {
                                stringResource(R.string.blocked_pause)
                            } else {
                                stringResource(R.string.blocked_close, blocker.name)
                            },
                        onClick = onClose,
                        modifier = Modifier.testTag("blocker_close")
                    )
                }
            }
        }
    }
}

@Composable
internal fun heroColors(sleptBadly: Boolean): Pair<Color, Color> =
    when {
        sleptBadly -> BlockedColor to OnProblemColor
        isSystemInDarkTheme() ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
    }

/** Null when there is nothing to show. A sleep on the charger never needs the measurement. */
private val BatterySleepStore.SleepSession.shownDeepSleep: Double?
    get() = deepSleepPercent ?: if (chargedDuringSleep) 0.0 else null

@Composable
private fun LastSleepCard(
    session: BatterySleepStore.SleepSession?,
    sleptBadly: Boolean,
    onOpenStats: () -> Unit,
    modifier: Modifier
) {
    val (container, content) = heroColors(sleptBadly)
    val context = LocalContext.current
    val deepSleep = session?.shownDeepSleep
    Column(
        modifier = modifier
            .returnTarget("last_sleep")
            .focusRing(RoundedCornerShape(22.dp), separated = true)
            .clip(RoundedCornerShape(22.dp))
            .background(container)
            .clickable(
                onClickLabel = stringResource(R.string.nav_stats),
                onClick = feedbackClick(onOpenStats)
            )
            .testTag("last_sleep")
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = if (deepSleep == null) Arrangement.Center else Arrangement.SpaceBetween
    ) {
        if (session == null || deepSleep == null) {
            NoSleepYet(content)
            return@Column
        }
        Column {
            Text(
                if (session.chargedDuringSleep) {
                    stringResource(R.string.stats_last_sleep)
                } else {
                    stringResource(
                        R.string.home_last_sleep,
                        formatSleepSessionDuration(session.durationMs)
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = content.copy(alpha = 0.85f)
            )
            Text(
                // Charging keeps the device awake, so deep sleep means nothing then.
                if (session.chargedDuringSleep) {
                    formatSleepSessionDuration(session.durationMs)
                } else {
                    "${deepSleep.toInt()}%"
                },
                fontSize = if (session.chargedDuringSleep) 52.sp else 76.sp,
                lineHeight = if (session.chargedDuringSleep) 58.sp else 82.sp,
                letterSpacing = (-3).sp,
                fontWeight = FontWeight.Bold,
                color = content
            )
            Text(
                stringResource(
                    if (session.chargedDuringSleep) {
                        R.string.home_slept_charging
                    } else {
                        R.string.home_deep_sleep
                    }
                ),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = content
            )
        }
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (session.chargedDuringSleep) {
                SleepBar(
                    fraction = session.endPercent / 100f,
                    lighterUpTo =
                        if (session.endPercent > session.startPercent) session.startPercent / 100f else 0f,
                    content = content
                )
            } else {
                SleepBar(fraction = deepSleep.toFloat() / 100f, content = content)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(session.startedAt, session.endedAt).forEach {
                    Text(
                        clockTime(context, it, session.endedAt),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = content.copy(alpha = 0.85f)
                    )
                }
            }
        }
        Column { SleepFacts(session, content) }
    }
}

@Composable
private fun LastSleepBanner(
    session: BatterySleepStore.SleepSession?,
    sleptBadly: Boolean,
    onOpenStats: () -> Unit
) {
    val (container, content) = heroColors(sleptBadly)
    val deepSleep = session?.shownDeepSleep
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .returnTarget("last_sleep")
            .focusRing(RoundedCornerShape(22.dp), separated = true)
            .clip(RoundedCornerShape(22.dp))
            .background(container)
            .clickable(
                onClickLabel = stringResource(R.string.nav_stats),
                onClick = feedbackClick(onOpenStats)
            )
            .testTag("last_sleep")
            .heightIn(min = if (deepSleep == null) 64.dp else 92.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (session == null || deepSleep == null) {
            NoSleepYet(content)
            return@Row
        }
        Text(
            if (session.chargedDuringSleep) {
                formatSleepSessionDuration(session.durationMs)
            } else {
                "${deepSleep.toInt()}%"
            },
            fontSize = if (session.chargedDuringSleep) 36.sp else 52.sp,
            lineHeight = if (session.chargedDuringSleep) 42.sp else 56.sp,
            letterSpacing = (-2).sp,
            fontWeight = FontWeight.Bold,
            color = content
        )
        Column {
            Text(
                if (session.chargedDuringSleep) {
                    stringResource(R.string.home_slept_charging)
                } else {
                    stringResource(
                        R.string.home_deep_sleep_of,
                        formatSleepSessionDuration(session.durationMs)
                    )
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = content
            )
            SleepFacts(session, content)
        }
    }
}

/** Laid out like any other card: the icon, then the title and its text. */
@Composable
private fun NoSleepYet(content: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_nav_sleep),
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = content
            )
            Text(
                stringResource(R.string.home_no_sleep_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = content
            )
        }
        Text(
            stringResource(R.string.home_no_sleep_text),
            style = MaterialTheme.typography.labelLarge,
            color = content.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun SleepFacts(session: BatterySleepStore.SleepSession, content: Color) {
    val battery =
        when {
            session.chargedDuringSleep && session.startPercent == session.endPercent ->
                stringResource(R.string.home_battery_stayed, session.endPercent)
            session.chargedDuringSleep ->
                stringResource(
                    R.string.home_battery_charged,
                    session.startPercent,
                    session.endPercent
                )
            else -> batteryUsed(session)
        }
    val openApp =
        session.openApp?.let { name ->
            session.openAppClosed
                ?.let { stringResource(R.string.home_app_closed, name, it) }
                ?: stringResource(R.string.home_app_stayed_open, name)
        }
    listOfNotNull(battery, openApp).forEach {
        Text(
            it,
            style = MaterialTheme.typography.bodyMedium,
            color = content
        )
    }
}

@Composable
internal fun batteryUsed(session: BatterySleepStore.SleepSession): String {
    val used = BatteryPercentRules.used(session.drainPercent, session.preciseDrainPercent)
    return stringResource(
        if (used.lessThan) R.string.home_battery_used_under else R.string.home_battery_used,
        used.value
    )
}

/** Deep sleep, or the battery: then [lighterUpTo] is the level before charging. */
@Composable
private fun SleepBar(fraction: Float, content: Color, lighterUpTo: Float = 0f) {
    val end = fraction.coerceIn(0f, 1f)
    val start = lighterUpTo.coerceIn(0f, end)
    Box(
        Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(CircleShape)
            .border(2.dp, content.copy(alpha = 0.55f), CircleShape)
    ) {
        Row(Modifier.fillMaxSize()) {
            listOf(start to 0.4f, end - start to 0.8f, 1f - end to 0f).forEach { (part, alpha) ->
                if (part > 0f) {
                    Box(
                        Modifier
                            .weight(part)
                            .fillMaxHeight()
                            .background(content.copy(alpha = alpha))
                    )
                }
            }
        }
    }
}

/** The time alone means today; an older sleep also says which day. */
private fun clockTime(context: Context, time: Long, sleepEndedAt: Long): String {
    val clock = DateFormat.getTimeFormat(context).format(Date(time))
    return if (DateUtils.isToday(sleepEndedAt)) {
        clock
    } else {
        "${DateUtils.formatDateTime(context, time, DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_WEEKDAY)} $clock"
    }
}

internal fun wirelessSetupNeeded(
    uiState: SleepManagerUiState,
    environment: HomeEnvironment
): Boolean =
    WirelessSetupRules.setupNeeded(
        wifiWanted = uiState.manageWifiEnabled,
        wifiReady = environment.wifiControlReady,
        bluetoothWanted = uiState.manageBluetoothEnabled,
        bluetoothReady = environment.bluetoothControlReady
    )
