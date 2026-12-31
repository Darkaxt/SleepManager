package com.med.sleepmanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R

@Composable
internal fun ClamshellOptionsCard(
    closedLidProtectionEnabled: Boolean,
    chargingSeparationSupported: Boolean,
    chargingSeparationEnabled: Boolean,
    sleepOnExternalDisplayDisconnect: Boolean,
    powerButtonSleepSupported: Boolean,
    powerButtonSleepsWithLidClosed: Boolean,
    onClosedLidProtectionChange: (Boolean) -> Unit,
    onChargingSeparationChange: (Boolean) -> Unit,
    onSleepOnExternalDisplayDisconnectChange: (Boolean) -> Unit,
    onPowerButtonSleepsWithLidClosedChange: (Boolean) -> Unit
) {
    // Two options only work together with the protection.
    @Composable
    fun needsProtection(description: Int) =
        stringResource(
            if (closedLidProtectionEnabled) description else R.string.clamshell_needs_protection
        )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ToggleCard(
            title = stringResource(R.string.clamshell_closed_lid_protection),
            subtitle = stringResource(R.string.clamshell_closed_lid_protection_description),
            checked = closedLidProtectionEnabled,
            onCheckedChange = onClosedLidProtectionChange
        )
        ToggleCard(
            title = stringResource(R.string.clamshell_sleep_on_display_disconnect),
            subtitle = needsProtection(R.string.clamshell_sleep_on_display_disconnect_description),
            checked = sleepOnExternalDisplayDisconnect,
            enabled = closedLidProtectionEnabled,
            onCheckedChange = onSleepOnExternalDisplayDisconnectChange
        )
        if (powerButtonSleepSupported) {
            ToggleCard(
                title = stringResource(R.string.clamshell_power_button_sleep),
                subtitle = needsProtection(R.string.clamshell_power_button_sleep_description),
                checked = powerButtonSleepsWithLidClosed,
                enabled = closedLidProtectionEnabled,
                onCheckedChange = onPowerButtonSleepsWithLidClosedChange
            )
        }
        if (chargingSeparationSupported) {
            ToggleCard(
                title = stringResource(R.string.clamshell_disable_charging_separation),
                subtitle = stringResource(R.string.clamshell_disable_charging_separation_description),
                checked = chargingSeparationEnabled,
                onCheckedChange = onChargingSeparationChange
            )
        }
    }
}
