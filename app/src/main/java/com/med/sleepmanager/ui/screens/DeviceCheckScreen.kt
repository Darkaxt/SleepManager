package com.med.sleepmanager.ui.screens

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.device.BackgroundReliability
import com.med.sleepmanager.device.DuraSpeed
import com.med.sleepmanager.rules.DeviceCheckFacts
import com.med.sleepmanager.rules.DeviceCheckGroup
import com.med.sleepmanager.rules.DeviceCheckId
import com.med.sleepmanager.rules.DeviceCheckItem
import com.med.sleepmanager.rules.DeviceCheckRules
import com.med.sleepmanager.rules.DeviceCheckStatus
import com.med.sleepmanager.ui.components.OnProblemColor
import com.med.sleepmanager.ui.components.ProblemColor
import com.med.sleepmanager.ui.components.SettingsCard
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.ownColumn
import com.med.sleepmanager.ui.controller.readable
import com.med.sleepmanager.ui.controller.returnTarget
import com.med.sleepmanager.ui.feedbackClick
import com.med.sleepmanager.ui.state.HomeEnvironment

/** Soft amber with dark text, readable on light and dark cards alike. */

internal fun deviceCheckItems(
    environment: HomeEnvironment,
    reliability: BackgroundReliability.Snapshot?,
    usesExactAlarms: Boolean,
    lidExpected: Boolean
): List<DeviceCheckItem> =
    DeviceCheckRules.items(
        DeviceCheckFacts(
            directAccess = environment.directRadioAvailable,
            helperInstalled = environment.helperInstalled,
            helperUnrestricted = environment.helperBatteryUnrestricted,
            helperWifiAllowed = environment.helperWifiControlAccess?.effectivelyAllowed != false,
            batteryUnrestricted = reliability?.batteryOptimization.asOk(),
            notificationsAllowed = environment.updateNotificationsAllowed,
            unusedAppRestrictionsOff = reliability?.unusedAppRestrictions.asOk(),
            exactAlarmsAllowed = environment.exactAlarmsAllowed.takeIf { usesExactAlarms },
            cleanerProtected = environment.backgroundCleaning?.selfProtected,
            cleanerActive = environment.backgroundCleaning?.canCloseApps == true,
            duraSpeedOff =
                when (environment.duraSpeed) {
                    DuraSpeed.State.ON -> false
                    DuraSpeed.State.OFF -> true
                    else -> null
                },
            duraSpeedPresent = environment.duraSpeed != DuraSpeed.State.ABSENT,
            lidSensorReadable =
                environment.closedLidProtectionSupported
                    .takeIf { it || lidExpected }
        )
    )

private fun BackgroundReliability.Status?.asOk(): Boolean? =
    when (this) {
        BackgroundReliability.Status.OK -> true
        BackgroundReliability.Status.NEEDS_ATTENTION -> false
        else -> null
    }

private class CheckTexts(
    @StringRes val title: Int,
    @StringRes val ok: Int,
    @StringRes val problem: Int,
    @StringRes val action: Int = R.string.check_allow
)

private val DeviceCheckId.texts: CheckTexts
    get() = when (this) {
        DeviceCheckId.BATTERY ->
            CheckTexts(R.string.check_battery, R.string.check_battery_ok, R.string.check_battery_problem)
        DeviceCheckId.NOTIFICATIONS ->
            CheckTexts(R.string.check_notifications, R.string.check_allowed, R.string.check_notifications_problem)
        DeviceCheckId.EXACT_ALARMS ->
            CheckTexts(R.string.check_alarms, R.string.check_alarms_ok, R.string.check_alarms_problem)
        DeviceCheckId.UNUSED_APP_RESTRICTIONS ->
            CheckTexts(
                R.string.check_unused, R.string.check_unused_ok,
                // The same switch, under the name each Android version gives it.
                when {
                    Build.VERSION.SDK_INT >= 35 -> R.string.check_unused_problem
                    Build.VERSION.SDK_INT >= 33 -> R.string.check_unused_problem_13
                    Build.VERSION.SDK_INT >= 31 -> R.string.check_unused_problem_12
                    else -> R.string.check_unused_problem_11
                },
                R.string.check_open_settings
            )
        DeviceCheckId.SYSTEM_ACCESS ->
            CheckTexts(R.string.check_access, R.string.check_access_ok, R.string.check_access_ok)
        DeviceCheckId.HELPER ->
            CheckTexts(
                R.string.check_helper, R.string.check_helper_ok, R.string.check_helper_problem,
                R.string.install
            )
        DeviceCheckId.HELPER_BACKGROUND ->
            CheckTexts(
                R.string.check_helper_background, R.string.check_allowed,
                R.string.check_helper_background_problem
            )
        DeviceCheckId.HELPER_WIFI ->
            CheckTexts(R.string.check_helper_wifi, R.string.check_allowed, R.string.check_helper_wifi_problem)
        DeviceCheckId.CLEANER ->
            CheckTexts(
                R.string.check_cleaner, R.string.check_cleaner_ok, R.string.check_cleaner_problem,
                R.string.check_protect
            )
        DeviceCheckId.DURASPEED ->
            CheckTexts(
                R.string.check_duraspeed, R.string.check_duraspeed_ok, R.string.check_duraspeed_problem,
                R.string.check_open_settings
            )
        DeviceCheckId.LID_SENSOR ->
            CheckTexts(
                R.string.check_lid, R.string.check_lid_ok, R.string.check_lid_problem,
                R.string.check_open_settings
            )
    }

@Composable
internal fun deviceCheckTitle(items: List<DeviceCheckItem>): String {
    val problems = DeviceCheckRules.problems(items)
    return if (problems == 0) {
        stringResource(R.string.check_title_ready, deviceName)
    } else {
        pluralStringResource(R.plurals.check_title_problems, problems, problems, deviceName)
    }
}

@Composable
internal fun DeviceCheckPage(
    items: List<DeviceCheckItem>,
    sideBySide: Boolean,
    header: FocusRequester,
    onFix: (DeviceCheckId) -> Unit
) {
    val groups = DeviceCheckGroup.entries.map { group -> group to items.filter { it.id.group == group } }
        .filter { it.second.isNotEmpty() }
    val card: @Composable (DeviceCheckGroup, List<DeviceCheckItem>, Modifier) -> Unit =
        { group, groupItems, modifier ->
            SettingsCard(modifier.testTag("check_${group.name.lowercase()}")) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        if (group == DeviceCheckGroup.PERMISSIONS) {
                            stringResource(R.string.check_group_permissions)
                        } else {
                            stringResource(R.string.check_group_firmware, deviceName)
                        },
                        modifier = Modifier.padding(start = 12.dp, top = 6.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    groupItems.forEach { CheckRow(it, onFix) }
                }
            }
        }
    if (sideBySide) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            groups.forEach { (group, groupItems) ->
                card(group, groupItems, Modifier.weight(1f).ownColumn(header))
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            groups.forEach { (group, groupItems) -> card(group, groupItems, Modifier) }
        }
    }
}

@Composable
private fun CheckRow(item: DeviceCheckItem, onFix: (DeviceCheckId) -> Unit) {
    val ok = item.status == DeviceCheckStatus.OK
    val texts = item.id.texts
    val content = if (ok) MaterialTheme.colorScheme.onSurface else OnProblemColor
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("check_${item.id.name.lowercase()}")
            .then(if (ok) Modifier.readable(shape) else Modifier)
            .clip(shape)
            .background(if (ok) Color.Transparent else ProblemColor)
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painterResource(if (ok) R.drawable.ic_check else R.drawable.ic_attention),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (ok) MaterialTheme.colorScheme.primary else content
        )
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(texts.title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = content
            )
            Text(
                stringResource(
                    when (item.status) {
                        DeviceCheckStatus.OK -> texts.ok
                        DeviceCheckStatus.CHECK -> R.string.check_duraspeed_unknown
                        DeviceCheckStatus.FIX -> texts.problem
                    }
                ),
                style = MaterialTheme.typography.labelLarge,
                color = if (ok) MaterialTheme.colorScheme.onSurfaceVariant else content
            )
        }
        if (!ok) {
            Row(Modifier.focusRing(CircleShape).padding(5.dp)) {
                Button(
                    onClick = feedbackClick { onFix(item.id) },
                    modifier = Modifier
                        .returnTarget(item.id.name)
                        .testTag("fix_${item.id.name.lowercase()}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OnProblemColor,
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(texts.action), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
