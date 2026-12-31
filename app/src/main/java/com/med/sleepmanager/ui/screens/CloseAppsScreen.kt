package com.med.sleepmanager.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.integration.ManagedApps
import com.med.sleepmanager.integration.SlotController
import com.med.sleepmanager.rules.GamePauseRules
import com.med.sleepmanager.ui.components.CardShape
import com.med.sleepmanager.ui.controller.ControllerHint
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.hintWhileFocused
import com.med.sleepmanager.ui.feedbackChange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class ClosableApp(val packageName: String, val label: String, val icon: ImageBitmap?)

/** Lets the user choose apps to close each time the device sleeps. */
@Composable
internal fun CloseAppsPage(
    context: Context,
    onChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val apps by produceState<List<ClosableApp>?>(null, context) {
        value = withContext(Dispatchers.IO) { loadApps(context) }
    }
    var selected by remember { mutableStateOf(AppPreferences.closeAppsDuringSleep(context)) }
    val loaded = apps

    LazyColumn(
        modifier = modifier.testTag("close_apps_list"),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                stringResource(R.string.close_apps_description),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (loaded == null) {
            item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        if (loaded?.isEmpty() == true) {
            item {
                Text(
                    stringResource(R.string.close_apps_empty),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        items(loaded.orEmpty(), key = { it.packageName }) { app ->
            AppRow(
                app = app,
                checked = app.packageName in selected,
                onCheckedChange = { close ->
                    AppPreferences.setCloseAppDuringSleep(context, app.packageName, close)
                    selected = AppPreferences.closeAppsDuringSleep(context)
                    onChanged()
                }
            )
        }
    }
}

@Composable
private fun AppRow(app: ClosableApp, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .focusRing(CardShape)
            .hintWhileFocused(if (checked) ControllerHint.TURN_OFF else ControllerHint.TURN_ON)
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = feedbackChange(onCheckedChange)
            )
            .heightIn(min = 64.dp)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.size(40.dp)) {
            app.icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(40.dp)) }
        }
        Column(Modifier.weight(1f)) {
            Text(
                app.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

private fun loadApps(context: Context): List<ClosableApp> {
    val packages = context.packageManager
    val homeApps =
        packages.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            0
        ).map { it.activityInfo.packageName }.toSet()
    val hidden = ManagedApps.packages(context) + SlotController.ALL_PACKAGES + homeApps
    val chosen = AppPreferences.closeAppsDuringSleep(context)
    return packages.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
        0
    )
        .map { it.activityInfo.applicationInfo }
        .distinctBy { it.packageName }
        .filter { info ->
            info.packageName !in hidden &&
                info.flags and ApplicationInfo.FLAG_SYSTEM == 0 &&
                GamePauseRules.isSafePackageName(info.packageName)
        }
        .map { info ->
            ClosableApp(
                packageName = info.packageName,
                label = info.loadLabel(packages).toString(),
                icon = runCatching { icon(context, info) }.getOrNull()
            )
        }
        // Chosen apps first, so the list shows at a glance what will be closed.
        .sortedWith(compareBy({ it.packageName !in chosen }, { it.label.lowercase() }))
}

private const val ICON_SIZE = 96

private fun icon(context: Context, info: ApplicationInfo): ImageBitmap {
    val drawable = info.loadIcon(context.packageManager)
    val bitmap = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, ICON_SIZE, ICON_SIZE)
    drawable.draw(Canvas(bitmap))
    return bitmap.asImageBitmap()
}
