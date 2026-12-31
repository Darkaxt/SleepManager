package com.med.sleepmanager.ui.screens

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.data.EventHistoryStore
import com.med.sleepmanager.ui.activity.ActivityEntries
import com.med.sleepmanager.ui.activity.ActivityEntry
import com.med.sleepmanager.ui.activity.ActivityEntryKind
import com.med.sleepmanager.ui.activity.ActivityTimelineBuilder
import com.med.sleepmanager.ui.components.InfoCard
import com.med.sleepmanager.ui.components.OnProblemColor
import com.med.sleepmanager.ui.components.ProblemColor
import com.med.sleepmanager.ui.components.UnfoldingChevron
import com.med.sleepmanager.ui.components.UnfoldingContent
import com.med.sleepmanager.ui.components.rememberUnfolding
import com.med.sleepmanager.ui.controller.ControllerHint
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.hintWhileFocused
import com.med.sleepmanager.ui.controller.readable
import com.med.sleepmanager.ui.feedbackClick
import java.util.Date

private val EntryShape = RoundedCornerShape(22.dp)

@Composable
internal fun ActivityLogPage(
    context: Context,
    refreshToken: Int = 0,
    wide: Boolean = true
) {
    // Parsing and grouping are stable until something new is recorded;
    // scrolling must not redo them.
    val entries = remember(context, refreshToken) {
        ActivityEntries.from(ActivityTimelineBuilder.build(EventHistoryStore.recent(context)))
    }
    var openEntry by rememberSaveable { mutableStateOf<Long?>(null) }

    if (entries.isEmpty()) {
        InfoCard(
            title = stringResource(R.string.activity_empty),
            text = stringResource(R.string.activity_empty_description)
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        var previousDay: String? = null
        entries.forEach { entry ->
            val day = dayName(context, entry.startedAt)
            if (day != previousDay) {
                Text(
                    day,
                    modifier = Modifier.padding(start = 4.dp, top = if (previousDay == null) 0.dp else 6.dp),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                previousDay = day
            }
            if (entry.kind == ActivityEntryKind.OTHER && !entry.problem) {
                QuietEntry(context, entry)
            } else {
                EntryCard(
                    context = context,
                    entry = entry,
                    wide = wide,
                    open = openEntry == entry.startedAt,
                    onToggle = {
                        openEntry = if (openEntry == entry.startedAt) null else entry.startedAt
                    }
                )
            }
        }
    }
}

@Composable
private fun EntryCard(
    context: Context,
    entry: ActivityEntry,
    wide: Boolean,
    open: Boolean,
    onToggle: () -> Unit
) {
    val container =
        if (entry.problem) ProblemColor else MaterialTheme.colorScheme.surfaceContainer
    val content = if (entry.problem) OnProblemColor else MaterialTheme.colorScheme.onSurface
    val quiet = if (entry.problem) OnProblemColor else MaterialTheme.colorScheme.onSurfaceVariant
    val hours = hours(context, entry)
    val unfolding = rememberUnfolding()

    Column(
        modifier = unfolding.modifier
            .fillMaxWidth()
            .focusRing(EntryShape)
            .hintWhileFocused(if (open) ControllerHint.HIDE_DETAILS else ControllerHint.SHOW_DETAILS)
            .clip(EntryShape)
            .background(container)
            .clickable(role = Role.Button, onClick = feedbackClick {
                unfolding.follow(opening = !open)
                onToggle()
            })
            .testTag("activity_entry")
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EntryIcon(
                when {
                    entry.problem -> R.drawable.ic_attention
                    entry.kind == ActivityEntryKind.SLEEP -> R.drawable.ic_nav_sleep
                    else -> R.drawable.ic_nav_activity
                },
                if (entry.problem) content else MaterialTheme.colorScheme.primary
            )
            Column(Modifier.weight(1f)) {
                Text(
                    title(entry),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = content
                )
                if (!wide) {
                    Text(hours, style = MaterialTheme.typography.bodyMedium, color = quiet)
                }
                Text(
                    entry.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = quiet
                )
            }
            if (wide) Text(hours, style = MaterialTheme.typography.bodyMedium, color = quiet)
            UnfoldingChevron(open, tint = content)
        }
        UnfoldingContent(open) { EntrySteps(context, entry, content, quiet) }
    }
}

@Composable
private fun EntrySteps(context: Context, entry: ActivityEntry, content: Color, quiet: Color) {
    Column(
        modifier = Modifier.padding(top = 10.dp).testTag("activity_steps"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Follows the text size, so that every step starts at the same place.
        val timeWidth =
            with(LocalDensity.current) {
                MaterialTheme.typography.bodyMedium.fontSize.toDp() *
                    if (DateFormat.is24HourFormat(context)) 2.9f else 5.1f
            }
        var previousTime: String? = null
        entry.steps.forEach { step ->
            val time = clock(context, step.timestamp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (time == previousTime) "" else time,
                    modifier = Modifier.width(timeWidth),
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.bodyMedium,
                    color = quiet
                )
                Text(
                    step.text,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight =
                        if (ActivityEntries.isProblem(step.text)) FontWeight.Bold else FontWeight.Normal,
                    color = content
                )
            }
            previousTime = time
        }
    }
}

/** Updates and restarts: worth a line, not a card. */
@Composable
private fun QuietEntry(context: Context, entry: ActivityEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .readable(EntryShape)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EntryIcon(R.drawable.ic_nav_about, MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            entry.steps.joinToString(". ") { it.text },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            clock(context, entry.startedAt),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EntryIcon(@DrawableRes icon: Int, tint: Color) {
    Icon(
        painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = tint
    )
}

@Composable
private fun title(entry: ActivityEntry): String =
    when (entry.kind) {
        ActivityEntryKind.SLEEP ->
            entry.endedAt?.let {
                stringResource(
                    R.string.activity_slept,
                    formatSleepSessionDuration(it - entry.startedAt)
                )
            } ?: stringResource(R.string.activity_sleep)
        ActivityEntryKind.WAKE -> stringResource(R.string.activity_wake)
        ActivityEntryKind.OTHER -> stringResource(R.string.activity_worth_checking)
    }

@Composable
private fun hours(context: Context, entry: ActivityEntry): String {
    val start = clock(context, entry.startedAt)
    val end = entry.endedAt?.let { clock(context, it) }
    return if (end == null || end == start) {
        start
    } else {
        stringResource(R.string.activity_from_to, start, end)
    }
}

private fun clock(context: Context, at: Long): String =
    DateFormat.getTimeFormat(context).format(Date(at))

@Composable
private fun dayName(context: Context, at: Long): String =
    when {
        DateUtils.isToday(at) -> stringResource(R.string.activity_today)
        DateUtils.isToday(at + DateUtils.DAY_IN_MILLIS) -> stringResource(R.string.activity_yesterday)
        else -> DateFormat.getMediumDateFormat(context).format(Date(at))
    }
