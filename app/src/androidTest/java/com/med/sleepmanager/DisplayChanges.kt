package com.med.sleepmanager

import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario

/**
 * Waits until Android has finished restarting the activity after `wm size` or
 * `wm density`. Recreating it before that fails now and then, because the
 * activity the test holds is destroyed in the meantime.
 */
internal fun ActivityScenario<MainActivity>.awaitDisplay(densityDpi: Int? = null) {
    val deadline = SystemClock.uptimeMillis() + 10_000L
    var last: MainActivity? = null
    var unchanged = 0
    while (unchanged < 3 && SystemClock.uptimeMillis() < deadline) {
        var current: MainActivity? = null
        runCatching {
            onActivity { activity ->
                current = activity.takeIf {
                    it.lifecycle.currentState == Lifecycle.State.RESUMED &&
                        (densityDpi == null || it.resources.configuration.densityDpi == densityDpi)
                }
            }
        }
        unchanged = if (current != null && current === last) unchanged + 1 else 0
        last = current
        SystemClock.sleep(100L)
    }
}
