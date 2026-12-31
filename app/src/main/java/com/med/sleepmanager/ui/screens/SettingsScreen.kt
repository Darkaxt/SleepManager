package com.med.sleepmanager.ui.screens

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.ui.components.LinkCard
import com.med.sleepmanager.ui.components.ToggleCard

/** Options about the app itself, opened from About. */
@Composable
internal fun SettingsPage(
    context: Context,
    automaticUpdateChecks: Boolean,
    useSystemColors: Boolean,
    onAutomaticUpdateChecksChange: (Boolean) -> Unit,
    onUseSystemColorsChange: (Boolean) -> Unit,
    onHideFromRecentsChange: (Boolean) -> Unit,
    onOpenAppInfo: () -> Unit
) {
    var advancedDiagnostics by remember {
        mutableStateOf(AppPreferences.advancedDiagnosticsEnabled(context))
    }
    var hideFromRecents by remember { mutableStateOf(AppPreferences.hideFromRecents(context)) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ToggleCard(
            title = stringResource(R.string.about_automatic_update_checks),
            subtitle = stringResource(R.string.about_automatic_update_checks_description),
            checked = automaticUpdateChecks,
            onCheckedChange = onAutomaticUpdateChecksChange
        )
        if (Build.VERSION.SDK_INT >= 31) {
            ToggleCard(
                title = stringResource(R.string.use_system_colors),
                subtitle = stringResource(R.string.use_system_colors_description),
                checked = useSystemColors,
                onCheckedChange = onUseSystemColorsChange
            )
        }
        ToggleCard(
            title = stringResource(R.string.about_hide_from_recents),
            subtitle = stringResource(R.string.about_hide_from_recents_description),
            checked = hideFromRecents,
            onCheckedChange = { hidden ->
                hideFromRecents = hidden
                onHideFromRecentsChange(hidden)
            }
        )
        ToggleCard(
            title = stringResource(R.string.activity_advanced_diagnostics),
            subtitle = stringResource(R.string.activity_advanced_diagnostics_description),
            checked = advancedDiagnostics,
            onCheckedChange = { enabled ->
                advancedDiagnostics = enabled
                AppPreferences.setAdvancedDiagnosticsEnabled(context, enabled)
            }
        )
        LinkCard(
            title = stringResource(R.string.about_android_app_info),
            subtitle = stringResource(R.string.about_android_app_info_description),
            onClick = onOpenAppInfo,
            external = true
        )
    }
}
