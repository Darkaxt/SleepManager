package com.med.sleepmanager.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Short messages shown inside the app, in place of Android toasts. */
@Stable
internal class AppMessages {
    internal class Message(val text: String)

    var current by mutableStateOf<Message?>(null)
        private set

    fun show(text: String) {
        current = Message(text)
    }

    fun dismiss(message: Message) {
        if (current === message) current = null
    }
}

internal val LocalAppMessages = staticCompositionLocalOf { AppMessages() }

private const val MESSAGE_MS = 3_000L
private const val MESSAGE_MS_PER_CHARACTER = 50L

@Composable
internal fun AppMessageHost(modifier: Modifier = Modifier) {
    val messages = LocalAppMessages.current
    val current = messages.current
    // Keeps the text while the message leaves the screen.
    var shown by remember { mutableStateOf<AppMessages.Message?>(null) }
    if (current != null) shown = current
    LaunchedEffect(current) {
        if (current != null) {
            delay(MESSAGE_MS + current.text.length * MESSAGE_MS_PER_CHARACTER)
            messages.dismiss(current)
        }
    }
    AnimatedVisibility(
        visible = current != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 }
    ) {
        val shape = RoundedCornerShape(22.dp)
        Text(
            shown?.text.orEmpty(),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .widthIn(max = 520.dp)
                .shadow(6.dp, shape)
                .background(MaterialTheme.colorScheme.inverseSurface, shape)
                .testTag("app_message")
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(horizontal = 20.dp, vertical = 13.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            textAlign = TextAlign.Center
        )
    }
}
