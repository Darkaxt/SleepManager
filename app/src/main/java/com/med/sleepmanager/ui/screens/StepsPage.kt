package com.med.sleepmanager.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.ui.components.MainButton
import com.med.sleepmanager.ui.components.QuietButton
import com.med.sleepmanager.ui.components.SettingsCard
import com.med.sleepmanager.ui.controller.entersFirst
import com.med.sleepmanager.ui.controller.readable
import com.med.sleepmanager.ui.controller.returnTarget

/** The button a [StepsPage] opens on with a controller. */
internal const val STEPS_ACTION = "steps_action"

/** One thing to do outside SleepManager: string resources for its title and its text. */
internal data class SetupStep(val title: Int, val text: Int)

/**
 * What to do on a page SleepManager cannot change, then the button that opens
 * it. The steps are out of sight once it is pressed, so they come first. The
 * button stays below them: reaching for it never scrolls them away.
 */
@Composable
internal fun ColumnScope.StepsPage(
    scroll: ScrollState,
    why: String,
    heading: Int,
    steps: List<SetupStep>,
    action: String,
    actionTag: String,
    status: String?,
    statusTag: String,
    onAction: () -> Unit,
    onLater: () -> Unit,
    note: Int? = null
) {
    ScrollPage(scroll) {
        SettingsCard(Modifier.readable().testTag("setup_steps")) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(why, style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                steps.forEachIndexed { index, step -> Step(index + 1, step.title, step.text) }
                note?.let {
                    Text(
                        stringResource(it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
    val main = remember { FocusRequester() }
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        status?.let {
            Text(
                it,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp).testTag(statusTag),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().entersFirst(main),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuietButton(stringResource(R.string.helper_install_later), onLater, Modifier.testTag("steps_later"))
            MainButton(
                action,
                onClick = onAction,
                modifier =
                    Modifier
                        .weight(1f)
                        .returnTarget(STEPS_ACTION)
                        .focusRequester(main)
                        .testTag(actionTag)
            )
        }
    }
}
