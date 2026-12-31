package com.med.sleepmanager.ui.screens

import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.BuildConfig
import com.med.sleepmanager.R
import com.med.sleepmanager.data.UpdateStateStore
import com.med.sleepmanager.rules.CheckAge
import com.med.sleepmanager.rules.CheckAgeRules
import com.med.sleepmanager.ui.components.ActionCard
import com.med.sleepmanager.ui.components.AttentionCard
import com.med.sleepmanager.ui.components.CardShape
import com.med.sleepmanager.ui.components.LinkCard
import com.med.sleepmanager.ui.components.UpdateAvailableCard
import com.med.sleepmanager.ui.controller.entersFirst
import com.med.sleepmanager.ui.controller.readable
import com.med.sleepmanager.ui.state.HomeEnvironment
import com.med.sleepmanager.ui.state.UpdateFlow
import com.med.sleepmanager.update.UpdateCheckResult
import com.med.sleepmanager.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PROJECT_URL = "https://github.com/Darkaxt/SleepManager"

/** What the app is, its updates, the state of the device and useful links. */
@Composable
internal fun AboutPage(
    context: Context,
    environment: HomeEnvironment,
    problems: Int,
    updateFlow: UpdateFlow,
    onOpenSettings: () -> Unit,
    onOpenDeviceCheck: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onUpdateStateChanged: () -> Unit,
    scrollToUpdates: Boolean = false,
    onScrolledToUpdates: () -> Unit = {}
) {
    val update = environment.availableUpdate
    val helperUpdate = environment.availableHelperUpdate
    val updatesRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(scrollToUpdates) {
        if (scrollToUpdates) {
            updatesRequester.bringIntoView()
            onScrolledToUpdates()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TaglineCard(environment)

        Column(
            modifier = Modifier.bringIntoViewRequester(updatesRequester),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (update != null || helperUpdate != null) {
                UpdateAvailableCard(update, helperUpdate, updateFlow, onOpenExternalUrl)
            }
            CheckForUpdatesCard(
                context = context,
                updateAvailable = update != null || helperUpdate != null,
                busy = updateFlow.downloading,
                onChecked = onUpdateStateChanged
            )
        }

        val deviceCheck = Modifier.testTag("open_device_check")
        val title = stringResource(R.string.about_device_check)
        if (problems == 0) {
            LinkCard(
                title = title,
                subtitle = stringResource(R.string.about_device_ready),
                onClick = onOpenDeviceCheck,
                modifier = deviceCheck,
                icon = R.drawable.ic_check
            )
        } else {
            AttentionCard(
                title = title,
                text = pluralStringResource(R.plurals.about_device_problems, problems, problems),
                onClick = onOpenDeviceCheck,
                modifier = deviceCheck
            )
        }
        LinkCard(
            title = stringResource(R.string.settings),
            subtitle = stringResource(R.string.about_settings_description),
            onClick = onOpenSettings,
            modifier = Modifier.testTag("open_settings"),
            icon = R.drawable.ic_settings
        )
        ProjectLinks(onOpenExternalUrl)

        if (BuildConfig.VERSION_NAME.contains("-dev")) {
            ActionCard(
                title = stringResource(R.string.about_simulate_update),
                subtitle = stringResource(R.string.about_simulate_update_description, "0.5.2"),
                action = stringResource(R.string.simulate),
                onClick = {
                    UpdateChecker.simulateAvailableUpdate(context = context, versionName = "0.5.2")
                    onUpdateStateChanged()
                }
            )
        }
    }
}

/** What the app does, in its own colors, with who makes it and which versions run. */
@Composable
private fun TaglineCard(environment: HomeEnvironment) {
    val (container, content) = heroColors(sleptBadly = false)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .readable(CardShape, separated = true)
            .clip(CardShape)
            .background(container)
            .testTag("about_version")
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            stringResource(R.string.about_tagline),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = content
        )
        Text(
            stringResource(R.string.about_version_and_author, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = content
        )
        Text(
            listOfNotNull(
                stringResource(R.string.about_android, Build.VERSION.RELEASE),
                when {
                    environment.directRadioAvailable -> null
                    environment.helperInstalled ->
                        environment.helperVersion
                            ?.let { stringResource(R.string.about_helper_short, it) }
                    else -> stringResource(R.string.about_helper_missing)
                }
            ).joinToString(" · "),
            style = MaterialTheme.typography.labelLarge,
            color = content.copy(alpha = 0.85f)
        )
    }
}

/** The button stays where it is while it works, so the focus does too. */
@Composable
private fun CheckForUpdatesCard(
    context: Context,
    updateAvailable: Boolean,
    busy: Boolean,
    onChecked: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val checkedAt = remember(running, updateAvailable) { UpdateStateStore.lastUpdateCheckSuccess(context) }
    ActionCard(
        title = stringResource(R.string.about_check_for_updates),
        subtitle =
            message ?: when {
                updateAvailable -> stringResource(R.string.about_update_available)
                checkedAt > 0L -> upToDate(checkedAt)
                else -> stringResource(R.string.about_not_checked)
            },
        action = stringResource(if (running) R.string.checking else R.string.check),
        onClick = {
            if (!running && !busy) {
                running = true
                message = null
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        UpdateChecker.check(context = context, force = true, notify = false)
                    }
                    message =
                        when (result) {
                            is UpdateCheckResult.Error -> R.string.about_unable_to_check
                            UpdateCheckResult.Disabled -> R.string.about_automatic_checks_disabled
                            UpdateCheckResult.NotDue -> R.string.about_update_check_already_running
                            else -> null
                        }?.let(context::getString)
                    running = false
                    onChecked()
                }
            }
        },
        modifier = Modifier.testTag("check_for_updates"),
        icon = R.drawable.ic_refresh
    )
}

@Composable
private fun upToDate(checkedAt: Long): String {
    val (age, count) = CheckAgeRules.age(checkedAt, System.currentTimeMillis())
    return when (age) {
        CheckAge.JUST_NOW -> stringResource(R.string.about_checked_just_now)
        CheckAge.MINUTES -> stringResource(R.string.about_checked_minutes, count)
        CheckAge.HOURS -> stringResource(R.string.about_checked_hours, count)
        CheckAge.DAYS -> pluralStringResource(R.plurals.about_checked_days, count, count)
    }
}

/** Two short links side by side, or one above the other on a narrow screen. */
@Composable
private fun ProjectLinks(onOpen: (String) -> Unit) {
    val link: @Composable (Int, Int, String, Modifier) -> Unit = { title, icon, url, modifier ->
        ExternalLink(stringResource(title), icon, modifier) { onOpen(url) }
    }
    val report: @Composable (Modifier) -> Unit = {
        link(R.string.about_report_issue, R.drawable.ic_bug, "$PROJECT_URL/issues", it)
    }
    val source: @Composable (Modifier) -> Unit = {
        link(R.string.about_source_code, R.drawable.ic_code, PROJECT_URL, it)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 430.dp) {
            val first = remember { FocusRequester() }
            Row(
                modifier = Modifier.entersFirst(first),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                report(Modifier.focusRequester(first).weight(1f))
                source(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                report(Modifier)
                source(Modifier)
            }
        }
    }
}

@Composable
private fun ExternalLink(
    title: String,
    @DrawableRes icon: Int,
    modifier: Modifier,
    onClick: () -> Unit
) = LinkCard(
    title = title,
    subtitle = null,
    onClick = onClick,
    modifier = modifier,
    icon = icon,
    external = true
)
