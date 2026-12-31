package com.med.sleepmanager.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import com.med.sleepmanager.R
import com.med.sleepmanager.device.BatterySaverSettings
import com.med.sleepmanager.device.BatterySaverSetup
import com.med.sleepmanager.rules.FirmwareScriptPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Prepares the file and says what to do on the firmware's own page, which
 * SleepManager cannot change. It leaves on its own once the permission is there.
 */
@Composable
internal fun ColumnScope.BatterySaverSetupPage(
    page: FirmwareScriptPage,
    scroll: ScrollState,
    onOpenFirmwarePage: () -> Unit,
    onReady: () -> Unit,
    onLater: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ready by rememberUpdatedState(onReady)
    var tried by rememberSaveable { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }

    val rootScript = page == FirmwareScriptPage.ROOT_SCRIPT
    val notDone =
        stringResource(
            if (rootScript) R.string.battery_saver_setup_not_done_root_script
            else R.string.battery_saver_setup_not_done
        )
    val notSaved = stringResource(R.string.battery_saver_setup_not_saved)

    // Back from the firmware page, or already allowed from a computer.
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(windowFocused) {
        if (!windowFocused) return@LaunchedEffect
        when {
            BatterySaverSettings.permissionGranted(context) -> ready()
            tried && !preparing -> message = notDone
        }
    }

    StepsPage(
        scroll = scroll,
        why = stringResource(R.string.battery_saver_setup_why),
        heading =
            if (rootScript) R.string.battery_saver_setup_steps_root_script
            else R.string.battery_saver_setup_steps,
        steps = if (rootScript) ROOT_SCRIPT_STEPS else RUN_SHELL_STEPS,
        note = R.string.battery_saver_setup_scope,
        action =
            stringResource(
                if (rootScript) R.string.battery_saver_setup_action_root_script
                else R.string.battery_saver_setup_action
            ),
        actionTag = "open_firmware_page",
        status = message,
        statusTag = "battery_saver_setup_status",
        onAction = {
            if (!preparing) {
                preparing = true
                message = null
                scope.launch {
                    val saved = withContext(Dispatchers.IO) { BatterySaverSetup.saveScript(context) }
                    if (saved) {
                        tried = true
                        onOpenFirmwarePage()
                    } else {
                        message = notSaved
                    }
                    preparing = false
                }
            }
        },
        onLater = onLater
    )
}

private val chooseFile =
    SetupStep(R.string.battery_saver_setup_choose, R.string.battery_saver_setup_choose_text)

private val RUN_SHELL_STEPS =
    listOf(
        chooseFile,
        SetupStep(R.string.battery_saver_setup_run, R.string.battery_saver_setup_run_text)
    )

private val ROOT_SCRIPT_STEPS =
    listOf(
        SetupStep(R.string.battery_saver_setup_find, R.string.battery_saver_setup_find_text),
        chooseFile,
        SetupStep(
            R.string.battery_saver_setup_run_root_script,
            R.string.battery_saver_setup_run_root_script_text
        )
    )
