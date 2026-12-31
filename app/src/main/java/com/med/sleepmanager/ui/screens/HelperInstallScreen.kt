package com.med.sleepmanager.ui.screens

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.integration.HelperController
import com.med.sleepmanager.update.HelperUpdateInfo
import com.med.sleepmanager.update.UpdateChecker
import com.med.sleepmanager.update.UpdateDownloadResult
import com.med.sleepmanager.update.UpdateFailureReason
import com.med.sleepmanager.update.UpdateInstaller
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The technical cause is only useful to a developer. */
@StringRes
internal fun UpdateDownloadResult.Failure.explain(): Int {
    Log.w("SleepManager", "Update failed: $message", cause)
    return when (reason) {
        UpdateFailureReason.OFFLINE -> R.string.update_failed_offline
        UpdateFailureReason.DOWNLOAD -> R.string.update_failed_download
        UpdateFailureReason.NOT_NEWER -> R.string.update_failed_not_newer
        UpdateFailureReason.INVALID_FILE -> R.string.update_failed_invalid
        UpdateFailureReason.NO_DIRECT_DOWNLOAD -> R.string.update_failed_no_direct
    }
}

/** Finds, downloads and checks the Helper, then opens the Android installer. */
@Stable
internal class HelperDownload(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onVerified: (String) -> Unit,
    private val onStateChanged: () -> Unit
) {
    var running by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
    private var percent by mutableStateOf<Int?>(null)

    /** "Downloading…", then "Downloading… 43%" when the size is known. */
    val buttonText: String
        get() =
            percent?.let { context.getString(R.string.downloading_percent, it) }
                ?: context.getString(R.string.downloading)

    fun start(known: HelperUpdateInfo?) {
        if (running) return
        running = true
        percent = null
        message = context.getString(R.string.about_preparing_helper)
        scope.launch {
            val apk = runCatching { download(known) }
            running = false
            apk.onSuccess {
                message = context.getString(R.string.about_helper_apk_verified)
                onVerified(it)
            }.onFailure {
                message = it.message ?: context.getString(R.string.update_failed_download)
                onStateChanged()
            }
        }
    }

    private suspend fun download(known: HelperUpdateInfo?): String {
        val info = withContext(Dispatchers.IO) {
            known ?: UpdateChecker.fetchLatestHelperForInstall(context)
        } ?: error(context.getString(R.string.about_no_helper_apk))
        check(info.directInstallAvailable) {
            context.getString(R.string.update_failed_no_direct)
        }
        message = context.getString(R.string.about_downloading_helper, info.versionName)
        val result = withContext(Dispatchers.IO) {
            UpdateInstaller.downloadAndVerifyHelper(context, info) { percent = it }
        }
        return when (result) {
            is UpdateDownloadResult.Success -> result.apk.absolutePath
            is UpdateDownloadResult.Failure -> error(context.getString(result.explain()))
        }
    }
}

@Composable
internal fun rememberHelperDownload(
    context: Context,
    onVerified: (String) -> Unit,
    onStateChanged: () -> Unit
): HelperDownload {
    val scope = rememberCoroutineScope()
    val verified by rememberUpdatedState(onVerified)
    val stateChanged by rememberUpdatedState(onStateChanged)
    return remember(context, scope) {
        HelperDownload(context, scope, { verified(it) }, { stateChanged() })
    }
}

/**
 * Says what Android will show before it shows it. The screen leaves on its
 * own once the Helper is installed.
 */
@Composable
internal fun ColumnScope.HelperInstallPage(
    scroll: ScrollState,
    installerReturnToken: Int,
    onLater: () -> Unit,
    onInstallVerified: (String) -> Unit,
    onStateChanged: () -> Unit
) {
    val context = LocalContext.current
    val helper = rememberHelperDownload(context, onInstallVerified, onStateChanged)
    var tried by rememberSaveable { mutableStateOf(false) }
    var seenReturn by rememberSaveable { mutableIntStateOf(installerReturnToken) }

    val notAllowed = stringResource(R.string.helper_install_not_allowed)
    val refused = stringResource(R.string.helper_install_refused)

    LaunchedEffect(installerReturnToken) {
        if (installerReturnToken == seenReturn) return@LaunchedEffect
        seenReturn = installerReturnToken
        helper.message =
            when {
                HelperController.isInstalled(context) -> null
                !UpdateInstaller.canRequestPackageInstalls(context) -> notAllowed
                else -> refused
            }
        onStateChanged()
    }

    StepsPage(
        scroll = scroll,
        why = stringResource(R.string.helper_install_why),
        heading = R.string.helper_install_next,
        steps = ANDROID_STEPS,
        action =
            when {
                helper.running -> helper.buttonText
                tried -> stringResource(R.string.helper_install_retry)
                else -> stringResource(R.string.helper_install_action)
            },
        actionTag = "install_helper",
        status = helper.message,
        statusTag = "install_helper_status",
        onAction = {
            tried = true
            helper.start(null)
        },
        onLater = onLater
    )
}

private val ANDROID_STEPS =
    listOf(
        SetupStep(R.string.helper_install_step_allow, R.string.helper_install_step_allow_text),
        SetupStep(R.string.helper_install_step_warning, R.string.helper_install_step_warning_text)
    )

@Composable
internal fun Step(number: Int, title: Int, text: Int) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(28.dp).background(colors.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                number.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onPrimary
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                stringResource(text),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}
