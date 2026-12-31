package com.med.sleepmanager.ui.state

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.med.sleepmanager.R
import com.med.sleepmanager.rules.InstallerOutcome
import com.med.sleepmanager.rules.UpdateFlowRules
import com.med.sleepmanager.rules.UpdateTarget
import com.med.sleepmanager.ui.screens.explain
import com.med.sleepmanager.update.HelperUpdateInfo
import com.med.sleepmanager.update.UpdateChecker
import com.med.sleepmanager.update.UpdateDownloadResult
import com.med.sleepmanager.update.UpdateInfo
import com.med.sleepmanager.update.UpdateInstaller
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Downloads and installs what is available, one APK after the other. It belongs
 * to the screen, not to a page: changing page does not stop a download.
 */
@Stable
internal class UpdateFlow(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onInstall: (String) -> Unit,
    private val onInstalled: (String) -> Unit,
    private val onChanged: () -> Unit
) {
    /** What is being downloaded or installed, or null. */
    var target by mutableStateOf<UpdateTarget?>(null)
        private set
    var downloading by mutableStateOf(false)
        private set
    var percent by mutableStateOf<Int?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    private var app: UpdateInfo? = null
    private var helper: HelperUpdateInfo? = null
    private var remaining = emptyList<UpdateTarget>()

    /** Says how the download is going, or what to do in the Android installer. */
    fun progressText(): String? {
        val name =
            when (target) {
                UpdateTarget.HELPER ->
                    context.getString(R.string.about_helper_short, helper?.versionName)
                UpdateTarget.APP ->
                    context.getString(R.string.about_sleepmanager_version, app?.versionName)
                null -> return null
            }
        val received = percent
        return when {
            !downloading -> context.getString(R.string.update_android_asks, name)
            received == null -> context.getString(R.string.update_downloading, name)
            else -> context.getString(R.string.update_downloading_percent, name, received)
        }
    }

    fun start(app: UpdateInfo?, helper: HelperUpdateInfo?) {
        if (downloading) return
        this.app = app
        this.helper = helper
        remaining = UpdateFlowRules.order(app = app != null, helper = helper != null)
        next()
    }

    /** The Android installer closed, or the permission page before it. */
    fun onInstallerReturn() {
        val installed = target ?: return
        if (downloading) return
        val stillNeeded =
            when (installed) {
                UpdateTarget.HELPER -> UpdateChecker.cachedHelperUpdate(context) != null
                // Installing the app closes it, so it did not happen if this runs.
                UpdateTarget.APP -> true
            }
        val outcome =
            UpdateFlowRules.outcome(stillNeeded, UpdateInstaller.canRequestPackageInstalls(context))
        onChanged()
        when (outcome) {
            InstallerOutcome.INSTALLED -> {
                onInstalled(context.getString(R.string.update_helper_done))
                next()
            }
            InstallerOutcome.NOT_ALLOWED -> stop(R.string.message_installs_not_allowed)
            InstallerOutcome.NOT_INSTALLED -> stop(R.string.update_not_installed)
        }
    }

    private fun next() {
        val target = remaining.firstOrNull()
        remaining = remaining.drop(1)
        this.target = target
        message = null
        percent = null
        if (target == null) return
        downloading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { download(target) }
            downloading = false
            when (result) {
                is UpdateDownloadResult.Success -> {
                    percent = 100
                    onInstall(result.apk.absolutePath)
                }
                is UpdateDownloadResult.Failure -> stop(result.explain())
            }
        }
    }

    private fun download(target: UpdateTarget): UpdateDownloadResult =
        when (target) {
            UpdateTarget.HELPER ->
                UpdateInstaller.downloadAndVerifyHelper(context, checkNotNull(helper)) { percent = it }
            UpdateTarget.APP ->
                UpdateInstaller.downloadAndVerify(context, checkNotNull(app)) { percent = it }
        }

    private fun stop(reason: Int) {
        target = null
        percent = null
        remaining = emptyList()
        message = context.getString(reason)
        onChanged()
    }
}
