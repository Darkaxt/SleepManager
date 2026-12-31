package com.med.sleepmanager

import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.View
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.med.sleepmanager.data.DiagnosticsStateStore

/**
 * Invisible window shown for a moment after wake, on top of a full-screen app.
 *
 * Android can keep drawing the status bar after wake although it reports it
 * as hidden. Taking and returning the window focus makes Android rebuild the
 * bars. An overlay window does not have this effect; it has to be an activity.
 */
class FullScreenRestoreActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var startedAt = 0L
    private var focused = false
    private var closing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        isShowing = true
        super.onCreate(savedInstanceState)
        removeTransitions()
        startedAt = SystemClock.elapsedRealtime()
        window.setWindowAnimations(0)
        setContentView(View(this).apply { setBackgroundColor(Color.TRANSPARENT) })
        WindowCompat.setDecorFitsSystemWindows(window, false)
        handler.postDelayed({ close() }, WATCHDOG_MS)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || focused || closing) return
        focused = true
        WindowInsetsControllerCompat(window, window.decorView).run {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        handler.postDelayed({ close() }, HOLD_MS)
    }

    /** Never stays open behind another window or while the screen is off. */
    override fun onStop() {
        super.onStop()
        close()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        isShowing = false
        super.onDestroy()
    }

    private fun close() {
        if (closing) return
        closing = true
        handler.removeCallbacksAndMessages(null)
        val elapsed = SystemClock.elapsedRealtime() - startedAt
        Log.i(TAG, "Full screen restore finished: focused=$focused elapsedMs=$elapsed")
        DiagnosticsStateStore.recordEvent(
            this,
            if (focused) "Wake → full screen restored" else "Wake → full screen could not be restored"
        )
        finishAndRemoveTask()
        removeTransitions()
    }

    private fun removeTransitions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    companion object {
        private const val TAG = "SleepManager"

        /** Shortest time confirmed to clear the bar on an Odin 3. */
        private const val HOLD_MS = 150L
        private const val WATCHDOG_MS = 1_800L

        /** Lets the app tell this window apart from a real visit by the user. */
        @Volatile
        var isShowing = false
            private set
    }
}
