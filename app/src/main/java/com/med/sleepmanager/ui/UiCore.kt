package com.med.sleepmanager.ui

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import com.med.sleepmanager.R

internal fun View.performSleepManagerFeedback() {
    if (isHapticFeedbackEnabled) {
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }
    if (isSoundEffectsEnabled) {
        playSoundEffect(SoundEffectConstants.CLICK)
    }
}

@Composable
internal fun feedbackClick(action: () -> Unit): () -> Unit {
    val view = LocalView.current
    return {
        view.performSleepManagerFeedback()
        action()
    }
}

@Composable
internal fun <T> feedbackChange(action: (T) -> Unit): (T) -> Unit {
    val view = LocalView.current
    return { value ->
        view.performSleepManagerFeedback()
        action(value)
    }
}

internal enum class AppSection {
    HOME,
    SLEEP,
    STATS,
    ACTIVITY_LOG,
    ABOUT
}

@get:StringRes
internal val AppSection.labelRes: Int
    get() = when (this) {
        AppSection.HOME -> R.string.nav_home
        AppSection.SLEEP -> R.string.nav_sleep
        AppSection.STATS -> R.string.nav_stats
        AppSection.ACTIVITY_LOG -> R.string.nav_activity_log
        AppSection.ABOUT -> R.string.nav_about
    }

/** Home and Sleep write their own title. */
@get:StringRes
internal val AppSection.titleRes: Int
    get() = labelRes

internal val AppSection.iconRes: Int
    get() = when (this) {
        AppSection.HOME -> R.drawable.ic_nav_home
        AppSection.SLEEP -> R.drawable.ic_nav_sleep
        AppSection.STATS -> R.drawable.ic_nav_stats
        AppSection.ACTIVITY_LOG -> R.drawable.ic_nav_activity
        AppSection.ABOUT -> R.drawable.ic_nav_about
    }

