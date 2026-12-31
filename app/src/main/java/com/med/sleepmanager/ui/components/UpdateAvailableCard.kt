package com.med.sleepmanager.ui.components

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.ui.controller.returnTarget
import com.med.sleepmanager.ui.state.UpdateFlow
import com.med.sleepmanager.update.HelperUpdateInfo
import com.med.sleepmanager.update.UpdateInfo

/**
 * The same card on Home and in About. It installs what is available right from
 * here and follows the download; its button stays focused the whole time.
 */
@Composable
internal fun UpdateAvailableCard(
    update: UpdateInfo?,
    helperUpdate: HelperUpdateInfo?,
    flow: UpdateFlow,
    onOpenUrl: (String) -> Unit
) {
    val directUpdate = update?.takeIf { it.directInstallAvailable }
    val directHelper = helperUpdate?.takeIf { it.directInstallAvailable }
    val page = update?.releaseUrl ?: helperUpdate?.releaseUrl
    val direct = directUpdate != null || directHelper != null
    val updateFocus = remember { FocusRequester() }
    val actions: @Composable () -> Unit = {
        if (direct && page != null) {
            QuietButton(
                stringResource(R.string.release_notes),
                { onOpenUrl(page) },
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
        SmallButton(
            stringResource(
                when {
                    flow.downloading -> R.string.downloading
                    direct -> R.string.update_action
                    else -> R.string.open
                }
            ),
            onClick = {
                when {
                    direct -> flow.start(directUpdate, directHelper)
                    page != null -> onOpenUrl(page)
                }
            },
            modifier = Modifier
                .focusRequester(updateFocus)
                .returnTarget("update")
                .testTag("update_action")
        )
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("update_available_card")
            // The D-pad arrives on Update, not on the link before it.
            .focusProperties { onEnter = { updateFocus.requestFocus() } }
            .focusGroup(),
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
        ) {
            val text: @Composable (Modifier) -> Unit = {
                UpdateAvailableText(update, helperUpdate, direct, flow, it)
            }
            if (maxWidth < 480.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    text(Modifier.padding(end = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) { actions() }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    text(Modifier.weight(1f))
                    actions()
                }
            }
        }
    }
}

@Composable
private fun UpdateAvailableText(
    update: UpdateInfo?,
    helperUpdate: HelperUpdateInfo?,
    direct: Boolean,
    flow: UpdateFlow,
    modifier: Modifier
) {
    val names =
        listOfNotNull(
            update?.let { stringResource(R.string.about_sleepmanager_version, it.versionName) },
            helperUpdate?.let { stringResource(R.string.about_helper_short, it.versionName) }
        ).joinToString(" · ")
    val content = MaterialTheme.colorScheme.onTertiaryContainer
    Column(modifier) {
        Text(
            stringResource(
                if (update != null && helperUpdate != null) {
                    R.string.updates_available
                } else {
                    R.string.update_available
                }
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = content
        )
        Text(
            flow.progressText() ?: flow.message ?: if (direct) {
                names
            } else {
                stringResource(R.string.update_from_github, names)
            },
            modifier = Modifier.testTag("update_status"),
            style = MaterialTheme.typography.labelLarge,
            color = content
        )
        if (flow.downloading) {
            // The label says it too, so nothing depends on seeing the bar.
            val received = flow.percent
            val bar = Modifier.fillMaxWidth().padding(top = 8.dp)
            if (received == null) {
                LinearProgressIndicator(modifier = bar)
            } else {
                LinearProgressIndicator(progress = { received / 100f }, modifier = bar, drawStopIndicator = {})
            }
        }
    }
}
