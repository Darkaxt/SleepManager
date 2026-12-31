package com.med.sleepmanager.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.rules.LiveState

/** A filled dot for something that is active, an empty one for something that is not. */
@Immutable
internal data class LiveStatus(val label: String, val active: Boolean)

@Composable
internal fun LiveState?.status(): LiveStatus? = this?.let { LiveStatus(stringResource(it.label), it.active) }

@Composable
internal fun LiveStateLabel(status: LiveStatus, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.testTag("live_state"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .size(8.dp)
                .then(
                    if (status.active) {
                        Modifier.background(colors.primary, CircleShape)
                    } else {
                        Modifier.border(1.5.dp, colors.outline, CircleShape)
                    }
                )
        )
        Text(
            status.label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1
        )
    }
}

private val LiveState.label: Int
    @StringRes get() =
        when (this) {
            LiveState.CONNECTED -> R.string.live_connected
            LiveState.NOT_CONNECTED -> R.string.live_not_connected
            LiveState.MAPPING -> R.string.live_active
            LiveState.PAUSED -> R.string.live_paused
            LiveState.SYNCING -> R.string.live_syncing
            LiveState.RUNNING -> R.string.live_running
            LiveState.STOPPED -> R.string.live_stopped
            LiveState.ON -> R.string.live_on
            LiveState.OFF -> R.string.live_off
            LiveState.ON_BATTERY -> R.string.live_on_battery
            LiveState.CHARGING -> R.string.live_charging
            LiveState.NOT_CHARGING -> R.string.live_not_charging
        }
