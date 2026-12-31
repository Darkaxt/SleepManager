package com.med.sleepmanager.ui.screens

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.rules.LiveStateRules
import com.med.sleepmanager.rules.PowerState
import com.med.sleepmanager.rules.RadioTextRules
import com.med.sleepmanager.rules.ScheduleRules
import com.med.sleepmanager.rules.SleepEffect
import com.med.sleepmanager.ui.components.AttentionCard
import com.med.sleepmanager.ui.components.CardShape
import com.med.sleepmanager.ui.components.LinkCard
import com.med.sleepmanager.ui.components.LiveStatus
import com.med.sleepmanager.ui.components.Segment
import com.med.sleepmanager.ui.components.SegmentedSelector
import com.med.sleepmanager.ui.components.SettingsCard
import com.med.sleepmanager.ui.components.StepperRow
import com.med.sleepmanager.ui.components.TitleWithStatus
import com.med.sleepmanager.ui.components.ToggleCard
import com.med.sleepmanager.ui.components.status
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.returnTarget
import com.med.sleepmanager.ui.feedbackClick
import com.med.sleepmanager.ui.state.HomeEnvironment
import com.med.sleepmanager.ui.state.SleepManagerUiState

/** The sections of the Sleep page. */
internal enum class SleepCategory {
    WIRELESS,
    RUNNING_GAME,
    SAVE_SYNC,
    INTEGRATIONS,
    LID,
    CONDITIONS;

    val icon: Int
        @DrawableRes get() =
            when (this) {
                WIRELESS -> R.drawable.ic_wifi
                RUNNING_GAME -> R.drawable.ic_gamepad
                SAVE_SYNC -> R.drawable.ic_sync
                INTEGRATIONS -> R.drawable.ic_apps
                LID -> R.drawable.ic_lid_lock
                CONDITIONS -> R.drawable.ic_timer
            }

    @Composable
    fun title(batterySaverShown: Boolean): String =
        stringResource(
            when (this) {
                WIRELESS ->
                    if (batterySaverShown) {
                        R.string.category_wireless
                    } else {
                        R.string.category_wireless_only
                    }
                RUNNING_GAME -> R.string.category_running_game
                SAVE_SYNC -> R.string.category_save_sync
                INTEGRATIONS -> R.string.category_integrations
                LID -> R.string.category_lid
                CONDITIONS -> R.string.category_conditions
            }
        )

    /** Only names what this device can do and, for apps, what is installed on it. */
    @Composable
    fun description(
        uiState: SleepManagerUiState,
        environment: HomeEnvironment,
        batterySaverShown: Boolean
    ): String =
        when (this) {
            WIRELESS ->
                stringResource(
                    if (batterySaverShown) {
                        R.string.category_wireless_description
                    } else {
                        R.string.category_wireless_only_description
                    }
                )
            RUNNING_GAME -> stringResource(R.string.category_running_game_description)
            SAVE_SYNC ->
                names(
                    stringResource(R.string.home_syncthing_fork) to (environment.selectedSyncthingTarget != null)
                )
            INTEGRATIONS ->
                names(
                    stringResource(R.string.integration_slot) to environment.slotAvailable,
                    tailscaleIntegrationName(environment) to environment.tailscaleInstalled,
                    stringResource(R.string.integration_raofflineproxy) to environment.raOfflineProxyInstalled
                ).ifEmpty { stringResource(R.string.category_integrations_none) }
            LID -> stringResource(R.string.category_lid_description)
            CONDITIONS -> conditionsSummary(uiState)
        }

    private fun names(vararg apps: Pair<String, Boolean>): String =
        apps.filter { it.second }.joinToString(", ") { it.first }

    companion object {
        /** A section without any usable option on this device is not shown. */
        fun available(environment: HomeEnvironment, lidExpected: Boolean): List<SleepCategory> =
            entries.filter { category ->
                when (category) {
                    RUNNING_GAME -> environment.directRadioAvailable
                    SAVE_SYNC -> environment.selectedSyncthingTarget != null
                    LID -> environment.closedLidProtectionSupported || lidExpected
                    else -> true
                }
            }
    }
}

/** What is set now, so the page only has to be opened to change it. */
@Composable
private fun conditionsSummary(uiState: SleepManagerUiState): String {
    val delay = uiState.sleepDelayMs
    val conditions =
        listOf(
            uiState.batteryConditionEnabled,
            uiState.notChargingOnly,
            uiState.scheduleEnabled,
            uiState.batterySaverMode != AppPreferences.BATTERY_SAVER_IGNORE
        ).count { it }
    return stringResource(
        R.string.category_conditions_summary,
        if (delay == 0L) {
            stringResource(R.string.delay_none)
        } else {
            stringResource(R.string.category_conditions_wait, delayLabel(delay))
        },
        if (conditions == 0) {
            stringResource(R.string.category_conditions_none)
        } else {
            pluralStringResource(R.plurals.category_conditions_count, conditions, conditions)
        }
    )
}

internal val SleepManagerUiState.sleepDelayMs: Long
    get() = if (customDelayEnabled) customDelayMs else sleepGraceMs

@Composable
internal fun SleepCategoryList(
    categories: List<SleepCategory>,
    /** Null when the list is its own page and cards open the section. */
    selected: SleepCategory?,
    uiState: SleepManagerUiState,
    environment: HomeEnvironment,
    batterySaverShown: Boolean,
    onSelect: (SleepCategory) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(if (selected == null) 10.dp else 8.dp)) {
        categories.forEach { category ->
            val title = category.title(batterySaverShown)
            val description = category.description(uiState, environment, batterySaverShown)
            val modifier = Modifier.testTag("category_${category.name.lowercase()}")
            if (selected == null) {
                LinkCard(
                    title = title,
                    subtitle = description,
                    onClick = { onSelect(category) },
                    modifier = modifier,
                    icon = category.icon,
                    returnKey = category.name
                )
            } else {
                CategoryTab(category, title, description, category == selected, modifier) {
                    onSelect(category)
                }
            }
        }
    }
}

/** The same card next to the open section, marked instead of opened. */
@Composable
private fun CategoryTab(
    category: SleepCategory,
    title: String,
    description: String,
    current: Boolean,
    modifier: Modifier,
    onSelect: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            // The options are on the right: going there opens them, like A.
            .onPreviewKeyEvent { event ->
                val right = event.key == Key.DirectionRight
                if (right && event.type == KeyEventType.KeyDown) onSelect()
                right
            }
            .returnTarget(category.name)
            .fillMaxWidth()
            .focusRing(CardShape, separated = current)
            .clip(CardShape)
            .background(if (current) colors.primary else colors.surfaceContainer)
            .selectable(selected = current, role = Role.Tab, onClick = feedbackClick(onSelect))
            .heightIn(min = 60.dp)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painterResource(category.icon),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (current) colors.onPrimary else colors.primary
        )
        Column {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
                color = if (current) colors.onPrimary else colors.onSurface
            )
            Text(
                description,
                style = MaterialTheme.typography.labelMedium,
                color = if (current) colors.onPrimary else colors.onSurfaceVariant
            )
        }
    }
}

/** The options of one section: a card each. */
@Composable
private fun OptionList(tag: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag(tag),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) { content() }
}

@Composable
internal fun WirelessOptions(
    wifiReady: Boolean,
    bluetoothReady: Boolean,
    manageWifi: Boolean,
    manageBluetooth: Boolean,
    batterySaverSupported: Boolean,
    batterySaverNeedsSetup: Boolean,
    manageBatterySaver: Boolean,
    wifiOn: Boolean?,
    bluetoothOn: Boolean?,
    batterySaverOn: Boolean,
    onWifiChange: (Boolean) -> Unit,
    onBluetoothChange: (Boolean) -> Unit,
    onBatterySaverChange: (Boolean) -> Unit,
    onSetUpBatterySaver: () -> Unit,
    onOpenDeviceCheck: () -> Unit
) {
    OptionList("wireless_options") {
        if (!wifiReady || !bluetoothReady) {
            AttentionCard(
                title = stringResource(R.string.wireless_needs_setup),
                text = stringResource(R.string.wireless_needs_setup_description),
                onClick = onOpenDeviceCheck
            )
        }
        ToggleCard(
            title = stringResource(R.string.wifi),
            subtitle = radioText(manageWifi, wifiOn.takeIf { wifiReady }),
            checked = manageWifi,
            onCheckedChange = onWifiChange,
            icon = R.drawable.ic_wifi,
            enabled = wifiReady || manageWifi,
            // Without its backend, the last known state may be an old one.
            status = LiveStateRules.onOff(wifiOn.takeIf { wifiReady }).status()
        )
        ToggleCard(
            title = stringResource(R.string.bluetooth),
            subtitle = radioText(manageBluetooth, bluetoothOn.takeIf { bluetoothReady }),
            checked = manageBluetooth,
            onCheckedChange = onBluetoothChange,
            icon = R.drawable.ic_bluetooth,
            enabled = bluetoothReady || manageBluetooth,
            status = LiveStateRules.onOff(bluetoothOn.takeIf { bluetoothReady }).status()
        )
        if (batterySaverSupported) {
            ToggleCard(
                title = stringResource(R.string.battery_saver),
                subtitle = batterySaverText(manageBatterySaver, batterySaverOn),
                checked = manageBatterySaver,
                onCheckedChange = onBatterySaverChange,
                icon = R.drawable.ic_battery,
                status = LiveStateRules.onOff(batterySaverOn).status()
            )
        } else if (batterySaverNeedsSetup) {
            LinkCard(
                title = stringResource(R.string.battery_saver),
                subtitle = stringResource(R.string.battery_saver_needs_setup),
                onClick = onSetUpBatterySaver,
                modifier = Modifier.testTag("set_up_battery_saver"),
                icon = R.drawable.ic_battery
            )
        }
    }
}

/** Says what will really happen: a radio that is off now is not turned on by waking up. */
@Composable
private fun radioText(managed: Boolean, on: Boolean?): String =
    stringResource(
        when (RadioTextRules.effect(managed, on, onDuringSleep = false)) {
            SleepEffect.CHANGED_THEN_BACK -> R.string.radio_off_then_on
            SleepEffect.ALREADY_THERE -> R.string.radio_already_off
            SleepEffect.CHANGED_STATE_UNKNOWN -> R.string.radio_off_then_as_before
            SleepEffect.LEFT_ALONE -> R.string.radio_left_alone
        }
    )

@Composable
private fun batterySaverText(managed: Boolean, on: Boolean): String =
    stringResource(
        when (RadioTextRules.effect(managed, on, onDuringSleep = true)) {
            SleepEffect.ALREADY_THERE -> R.string.battery_saver_already_on
            SleepEffect.LEFT_ALONE -> R.string.radio_left_alone
            else -> R.string.battery_saver_on_then_off
        }
    )

@Composable
internal fun RunningGameOptions(
    pauseSound: Boolean,
    statusBarFixSupported: Boolean,
    statusBarFix: Boolean,
    warnWhenBlocked: Boolean,
    cleanerActive: Boolean,
    protectFromCleaner: Boolean,
    appsToClose: Int,
    onPauseSoundChange: (Boolean) -> Unit,
    onStatusBarFixChange: (Boolean) -> Unit,
    onWarnWhenBlockedChange: (Boolean) -> Unit,
    onProtectFromCleanerChange: (Boolean) -> Unit,
    onChooseApps: () -> Unit
) {
    OptionList("running_game_options") {
        ToggleCard(
            title = stringResource(R.string.pause_game),
            subtitle = stringResource(R.string.pause_game_description),
            checked = pauseSound,
            onCheckedChange = onPauseSoundChange
        )
        if (statusBarFixSupported) {
            ToggleCard(
                title = stringResource(R.string.restore_full_screen),
                subtitle = stringResource(R.string.restore_full_screen_description),
                checked = statusBarFix,
                onCheckedChange = onStatusBarFixChange
            )
        }
        ToggleCard(
            title = stringResource(R.string.warn_blocked),
            subtitle = stringResource(R.string.warn_blocked_description),
            checked = warnWhenBlocked,
            onCheckedChange = onWarnWhenBlockedChange
        )
        if (cleanerActive) {
            ToggleCard(
                title = stringResource(R.string.protect_open_game),
                subtitle = stringResource(R.string.protect_open_game_description),
                checked = protectFromCleaner,
                onCheckedChange = onProtectFromCleanerChange
            )
        }
        LinkCard(
            title = stringResource(R.string.close_apps),
            subtitle =
                if (appsToClose == 0) {
                    stringResource(R.string.close_apps_none)
                } else {
                    pluralStringResource(R.plurals.close_apps_count, appsToClose, appsToClose)
                },
            onClick = onChooseApps,
            modifier = Modifier.testTag("choose_apps_to_close")
        )
    }
}

/** All delays in one list. From one minute on, Android needs an exact alarm. */
internal object SleepDelays {
    const val FIRST_ALARM_DELAY_MS = 60_000L

    val steps = listOf(
        0L, 5_000L, 10_000L, 60_000L, 120_000L, 180_000L, 300_000L,
        600_000L, 900_000L, 1_800_000L, 3_600_000L
    )

    fun next(currentMs: Long, direction: Int): Long =
        if (direction > 0) {
            steps.firstOrNull { it > currentMs } ?: steps.last()
        } else {
            steps.lastOrNull { it < currentMs } ?: steps.first()
        }
}

@Composable
private fun delayLabel(delayMs: Long): String {
    val seconds = delayMs / 1000L
    return when {
        seconds == 0L -> stringResource(R.string.delay_none)
        seconds < 60L -> stringResource(R.string.delay_seconds, seconds.toInt())
        seconds < 3600L -> stringResource(R.string.delay_minutes, (seconds / 60L).toInt())
        else -> stringResource(R.string.duration_1_hour)
    }
}

private const val MINUTES_PER_DAY = 24 * 60
private const val SCHEDULE_STEP_MINUTES = 30

/** Moves to the next half hour, so any time picked in an older version stays reachable. */
internal fun stepSchedule(minutes: Int, direction: Int): Int {
    val next =
        if (direction > 0) {
            (minutes / SCHEDULE_STEP_MINUTES + 1) * SCHEDULE_STEP_MINUTES
        } else {
            (minutes + SCHEDULE_STEP_MINUTES - 1) / SCHEDULE_STEP_MINUTES * SCHEDULE_STEP_MINUTES -
                SCHEDULE_STEP_MINUTES
        }
    return Math.floorMod(next, MINUTES_PER_DAY)
}

@Composable
internal fun ConditionOptions(
    delayMs: Long,
    batteryConditionEnabled: Boolean,
    batteryBelowPercent: Int,
    notChargingOnly: Boolean,
    batterySaverMode: String,
    scheduleEnabled: Boolean,
    scheduleStartMinutes: Int,
    scheduleEndMinutes: Int,
    batteryPercent: Int?,
    power: PowerState,
    batterySaverOn: Boolean,
    onDelayChange: (Long) -> Unit,
    onBatteryConditionEnabledChange: (Boolean) -> Unit,
    onBatteryBelowPercentChange: (Int) -> Unit,
    onNotChargingOnlyChange: (Boolean) -> Unit,
    onBatterySaverModeChange: (String) -> Unit,
    onScheduleEnabledChange: (Boolean) -> Unit,
    onScheduleStartChange: (Int) -> Unit,
    onScheduleEndChange: (Int) -> Unit
) {
    val context = LocalContext.current
    // Follows the 12 or 24-hour choice made in the Android settings.
    val clock = remember(context) { DateFormat.getTimeFormat(context) }
    OptionList("condition_options") {
        SettingsCard {
            StepperRow(
                title = stringResource(R.string.delay_title),
                subtitle = stringResource(R.string.delay_description),
                value = delayLabel(delayMs),
                canDecrease = delayMs > SleepDelays.steps.first(),
                canIncrease = delayMs < SleepDelays.steps.last(),
                onStep = { onDelayChange(SleepDelays.next(delayMs, it)) },
                tag = "delay",
                whole = true
            )
        }
        ToggleCard(
            title = stringResource(R.string.condition_battery),
            subtitle = stringResource(
                if (batteryConditionEnabled) R.string.condition_battery_on else R.string.condition_battery_off
            ),
            checked = batteryConditionEnabled,
            onCheckedChange = onBatteryConditionEnabledChange,
            status =
                batteryPercent?.let {
                    LiveStatus(
                        stringResource(R.string.live_battery_level, it),
                        active = it < batteryBelowPercent
                    )
                },
            content =
                if (batteryConditionEnabled) {
                    {
                        StepperRow(
                            title = stringResource(R.string.condition_battery_below),
                            subtitle = null,
                            value = stringResource(R.string.stats_percent_int_value, batteryBelowPercent),
                            canDecrease = batteryBelowPercent > 10,
                            canIncrease = batteryBelowPercent < 90,
                            onStep = {
                                onBatteryBelowPercentChange(
                                    (batteryBelowPercent + it * 10).coerceIn(10, 90)
                                )
                            },
                            tag = "battery_threshold"
                        )
                    }
                } else {
                    null
                }
        )
        ToggleCard(
            title = stringResource(R.string.condition_unplugged),
            subtitle = stringResource(
                if (notChargingOnly) R.string.condition_unplugged_on else R.string.condition_unplugged_off
            ),
            checked = notChargingOnly,
            onCheckedChange = onNotChargingOnlyChange,
            status = LiveStateRules.power(power).status()
        )
        ToggleCard(
            title = stringResource(R.string.condition_hours),
            subtitle = stringResource(
                if (scheduleEnabled) R.string.condition_hours_on else R.string.condition_hours_off
            ),
            checked = scheduleEnabled,
            onCheckedChange = onScheduleEnabledChange,
            content =
                if (scheduleEnabled) {
                    {
                        StepperRow(
                            title = stringResource(R.string.condition_from),
                            subtitle = null,
                            value = ScheduleRules.timeOfDay(scheduleStartMinutes, clock),
                            canDecrease = true,
                            canIncrease = true,
                            onStep = { onScheduleStartChange(stepSchedule(scheduleStartMinutes, it)) },
                            tag = "schedule_from"
                        )
                        StepperRow(
                            title = stringResource(R.string.condition_to),
                            subtitle = null,
                            value = ScheduleRules.timeOfDay(scheduleEndMinutes, clock),
                            canDecrease = true,
                            canIncrease = true,
                            onStep = { onScheduleEndChange(stepSchedule(scheduleEndMinutes, it)) },
                            tag = "schedule_to"
                        )
                    }
                } else {
                    null
                }
        )
        BatterySaverCondition(batterySaverMode, batterySaverOn, onBatterySaverModeChange)
    }
}

@Composable
private fun BatterySaverCondition(mode: String, on: Boolean, onChange: (String) -> Unit) {
    SettingsCard {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TitleWithStatus(LiveStateRules.onOff(on).status()) {
                Text(
                    stringResource(R.string.condition_battery_saver),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                stringResource(
                    when (mode) {
                        AppPreferences.BATTERY_SAVER_ON -> R.string.condition_battery_saver_when_on
                        AppPreferences.BATTERY_SAVER_OFF -> R.string.condition_battery_saver_when_off
                        else -> R.string.condition_battery_saver_any
                    }
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SegmentedSelector(
                segments =
                    listOf(
                        R.string.condition_any to AppPreferences.BATTERY_SAVER_IGNORE,
                        R.string.condition_when_on to AppPreferences.BATTERY_SAVER_ON,
                        R.string.condition_when_off to AppPreferences.BATTERY_SAVER_OFF
                    ).map { (label, value) ->
                        val text = stringResource(label)
                        Segment(
                            value = value,
                            label = text,
                            tag = "battery_saver_mode_$value",
                            description = stringResource(R.string.battery_saver_option, text)
                        )
                    },
                selected = mode,
                onSelect = onChange,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }
}

/** Marks a recommended option in both the first launch and the Sleep page. */
internal data class RecommendedOption(@StringRes val title: Int, @StringRes val description: Int)

internal fun recommendedOptions(
    environment: HomeEnvironment,
    batterySaverSupported: Boolean,
    statusBarFixSupported: Boolean
): List<RecommendedOption> =
    buildList {
        add(
            RecommendedOption(
                R.string.home_wireless,
                if (environment.radioBackendAvailable) {
                    R.string.setup_wireless_description
                } else {
                    R.string.setup_wireless_helper_description
                }
            )
        )
        if (batterySaverSupported) {
            add(RecommendedOption(R.string.battery_saver, R.string.setup_battery_saver_description))
        }
        if (environment.directRadioAvailable) {
            add(RecommendedOption(R.string.pause_game, R.string.setup_pause_description))
        }
        if (statusBarFixSupported) {
            add(RecommendedOption(R.string.restore_full_screen, R.string.setup_status_bar_description))
        }
    }
