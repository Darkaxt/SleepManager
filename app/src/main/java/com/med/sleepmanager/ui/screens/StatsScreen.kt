package com.med.sleepmanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.med.sleepmanager.R
import com.med.sleepmanager.data.BatterySleepStore
import com.med.sleepmanager.rules.BatteryPercentRules
import com.med.sleepmanager.rules.PowerState
import com.med.sleepmanager.ui.components.CardShape
import com.med.sleepmanager.ui.components.OnProblemColor
import com.med.sleepmanager.ui.components.ProblemColor
import com.med.sleepmanager.ui.components.UnfoldingChevron
import com.med.sleepmanager.ui.components.UnfoldingContent
import com.med.sleepmanager.ui.components.rememberUnfolding
import com.med.sleepmanager.ui.components.SmallButton
import com.med.sleepmanager.ui.components.problemButtonColors
import com.med.sleepmanager.ui.controller.ControllerHint
import com.med.sleepmanager.ui.controller.entersFirst
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.focusRingWhen
import com.med.sleepmanager.ui.controller.hintWhileFocused
import com.med.sleepmanager.ui.controller.readable
import com.med.sleepmanager.ui.feedbackClick
import java.util.Locale

private val TileShape = RoundedCornerShape(22.dp)

/** What matters first, then the history, then the figures behind it. */
@Composable
internal fun BatteryStatsPage(
    dashboard: BatterySleepStore.Dashboard,
    stats: BatterySleepStore.Stats,
    width: Dp
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BatteryTile(dashboard, stats)
        KeyFigures(stats, sideBySide = width >= 480.dp)
        BatteryHistoryCard(wide = width >= 480.dp)
        StatsDetails(stats)
    }
}

@Composable
private fun BatteryTile(
    dashboard: BatterySleepStore.Dashboard,
    stats: BatterySleepStore.Stats
) {
    val (container, content) = heroColors(sleptBadly = false)
    val power =
        stringResource(
            when (dashboard.currentPower) {
                PowerState.ON_BATTERY -> R.string.stats_on_battery
                PowerState.CHARGING -> R.string.stats_charging
                PowerState.PLUGGED_IN_NOT_CHARGING -> R.string.stats_not_charging
            }
        )
    val charge = stats.currentChargeMah
    val capacity = stats.estimatedCapacityMah
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .readable(TileShape, separated = true)
            .clip(TileShape)
            .background(container)
            .testTag("stats_battery")
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                dashboard.currentPercent
                    ?.let { "${BatteryPercentRules.level(it, stats.currentPrecisePercent)}%" }
                    ?: stringResource(R.string.stats_dash),
                fontSize = 52.sp,
                lineHeight = 56.sp,
                letterSpacing = (-2).sp,
                fontWeight = FontWeight.Bold,
                color = content
            )
            Column {
                Text(
                    stats.estimatedHoursRemaining?.let { standbyLeft(it) }
                        ?: stringResource(R.string.stats_standby_later),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = content
                )
                Text(
                    if (charge != null && capacity != null) {
                        stringResource(
                            R.string.stats_power_and_charge,
                            power,
                            formatMah(charge),
                            formatMah(capacity)
                        )
                    } else {
                        power
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = content
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(content.copy(alpha = 0.28f))
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((dashboard.currentPercent ?: 0).coerceIn(0, 100) / 100f)
                    .clip(CircleShape)
                    .background(content)
            )
        }
    }
}

@Composable
private fun standbyLeft(hours: Double): String {
    val whole = hours.toInt().coerceAtLeast(1)
    return if (whole >= 48) {
        pluralStringResource(R.plurals.stats_standby_days_left, whole / 24, whole / 24)
    } else {
        pluralStringResource(R.plurals.stats_standby_hours_left, whole, whole)
    }
}

private class KeyFigure(val label: String, val value: String, val note: String)

@Composable
private fun KeyFigures(stats: BatterySleepStore.Stats, sideBySide: Boolean) {
    val last = stats.lastSession
    val dash = stringResource(R.string.stats_dash)
    val average = stringResource(R.string.stats_7_day_average)
    val noAverage = stringResource(R.string.stats_needs_long_sleep)
    val figures =
        listOf(
            KeyFigure(
                stringResource(R.string.stats_last_sleep),
                last?.let { formatSleepSessionDuration(it.durationMs) } ?: dash,
                when {
                    last == null -> stringResource(R.string.stats_no_sleep_yet)
                    last.chargedDuringSleep -> stringResource(R.string.stats_charging_during_sleep)
                    else -> batteryUsed(last)
                }
            ),
            KeyFigure(
                stringResource(R.string.stats_deep_sleep),
                stats.averageDeepSleepPercent?.let {
                    stringResource(R.string.stats_percent_value, formatPercentOneDecimal(it))
                } ?: dash,
                if (stats.averageDeepSleepPercent != null) average else noAverage
            ),
            KeyFigure(
                stringResource(R.string.stats_sleep_drain),
                stats.averageDrainPerHour?.let {
                    stringResource(R.string.stats_percent_per_hour_value, formatDrainRate(it))
                } ?: dash,
                if (stats.averageDrainPerHour != null) average else noAverage
            )
        )
    if (sideBySide) {
        val first = remember { FocusRequester() }
        Row(
            modifier = Modifier.entersFirst(first).fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            figures.forEachIndexed { index, figure ->
                Column(
                    modifier = Modifier
                        .testTag("stats_figure_$index")
                        .then(if (index == 0) Modifier.focusRequester(first) else Modifier)
                        .weight(1f)
                        .fillMaxHeight()
                        .readable(TileShape)
                        .clip(TileShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    FigureLabel(figure.label)
                    FigureValue(figure.value)
                    FigureNote(figure.note)
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .readable(TileShape)
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            figures.forEach { figure ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        FigureLabel(figure.label)
                        FigureNote(figure.note)
                    }
                    FigureValue(figure.value)
                }
            }
        }
    }
}

@Composable
private fun FigureLabel(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)

@Composable
private fun FigureValue(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )

@Composable
private fun FigureNote(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

/** The figures behind the page, closed until someone asks for them. */
@Composable
private fun StatsDetails(stats: BatterySleepStore.Stats) {
    var open by rememberSaveable { mutableStateOf(false) }
    val dash = stringResource(R.string.stats_dash)
    val rate: @Composable (Double?) -> String = { value ->
        value?.let { stringResource(R.string.stats_percent_per_hour_value, formatDrainRate(it)) } ?: dash
    }
    val unfolding = rememberUnfolding()
    Column(unfolding.modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .focusRing(TileShape)
                .hintWhileFocused(
                    if (open) ControllerHint.HIDE_DETAILS else ControllerHint.SHOW_DETAILS
                )
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(role = Role.Button, onClick = feedbackClick {
                    unfolding.follow(opening = !open)
                    open = !open
                })
                .testTag("stats_details")
                .heightIn(min = 64.dp)
                .padding(horizontal = 18.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.stats_details),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    if (stats.averageSessionCount == 0) {
                        stringResource(R.string.stats_details_none)
                    } else {
                        pluralStringResource(
                            R.plurals.stats_details_count,
                            stats.averageSessionCount,
                            stats.averageSessionCount
                        )
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            UnfoldingChevron(open, tint = MaterialTheme.colorScheme.primary)
        }
        UnfoldingContent(open) {
            Column(
                modifier = Modifier.padding(top = 10.dp).testTag("stats_details_content"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailGroup(
                    stringResource(R.string.stats_sleep_drain),
                    listOf(
                        stringResource(R.string.stats_best) to rate(stats.bestDrainPerHour),
                        stringResource(R.string.stats_average) to rate(stats.averageDrainPerHour),
                        stringResource(R.string.stats_worst) to rate(stats.worstDrainPerHour)
                    )
                )
                DetailGroup(
                    stringResource(R.string.stats_battery),
                    listOf(
                        stringResource(R.string.stats_capacity) to (
                            stats.estimatedCapacityMah
                                ?.let { stringResource(R.string.stats_approx_mah_value, formatMah(it)) }
                                ?: dash
                        ),
                        stringResource(R.string.stats_health) to (
                            stats.batteryHealthPercent
                                ?.let { stringResource(R.string.stats_percent_value, formatMah(it)) }
                                ?: dash
                        ),
                        stringResource(R.string.stats_full_standby) to (
                            stats.estimatedHoursFromFull?.let { fullStandby(it) } ?: dash
                        )
                    )
                )
            }
        }
    }
}

/** Three short figures under one title, in one card like the rest of the page. */
@Composable
private fun DetailGroup(title: String, figures: List<Pair<String, String>>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .readable(TileShape)
            .clip(TileShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            figures.forEachIndexed { index, (label, value) ->
                if (index > 0) VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.weight(1f)) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        value,
                        style = MaterialTheme.typography.titleMedium,
                        letterSpacing = 0.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun fullStandby(hours: Double): String {
    val whole = hours.toInt().coerceAtLeast(1)
    return if (whole >= 48) {
        pluralStringResource(R.plurals.stats_days_count, whole / 24, whole / 24)
    } else {
        stringResource(R.string.stats_hours, whole)
    }
}

@Composable
internal fun StatsCard(
    title: String,
    modifier: Modifier = Modifier,
    /** False when the card has its own stops for a controller. */
    readable: Boolean = true,
    /** A part of the card has the focus, shown around all of it. */
    ringed: Boolean = false,
    /** Less room around the content, for a card that must fit a low screen. */
    compact: Boolean = false,
    /** Shown at the end of the title line. */
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (readable) Modifier.readable() else Modifier.focusRingWhen(ringed, TileShape)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = if (compact) 12.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                action?.invoke()
            }
            content()
        }
    }
}

internal fun formatMah(value: Double): String =
    String.format(Locale.US, "%.0f", value)

internal fun formatPercentOneDecimal(value: Double): String =
    String.format(Locale.US, "%.1f", value)

internal fun formatPercentTwoDecimals(value: Double): String =
    String.format(Locale.US, "%.2f", value)

/** Something SleepManager changed for the sleep could not be put back. */
@Composable
internal fun PendingRestoreCard(
    problem: String,
    onForget: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(ProblemColor)
            .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.stats_pending_restore_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = OnProblemColor
            )
            Text(
                stringResource(R.string.stats_pending_restore_description),
                style = MaterialTheme.typography.labelLarge,
                color = OnProblemColor
            )
            Text(
                problem,
                style = MaterialTheme.typography.labelMedium,
                color = OnProblemColor.copy(alpha = 0.8f)
            )
        }
        SmallButton(
            stringResource(R.string.stats_forget_pending_restore),
            onForget,
            colors = problemButtonColors()
        )
    }
}

@Composable
internal fun formatSleepSessionDuration(durationMs: Long): String {
    val totalMinutes = (durationMs / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L ->
            stringResource(R.string.stats_hours_minutes, hours, minutes)
        hours > 0L ->
            stringResource(R.string.stats_hours, hours)
        totalMinutes > 0L ->
            stringResource(R.string.stats_minutes, totalMinutes)
        else ->
            stringResource(R.string.stats_under_one_minute)
    }
}

internal fun formatDrainRate(value: Double): String =
    when {
        value < 0.01 -> "<0.01"
        value < 1.0 -> String.format(Locale.US, "%.2f", value)
        else -> String.format(Locale.US, "%.1f", value)
    }

