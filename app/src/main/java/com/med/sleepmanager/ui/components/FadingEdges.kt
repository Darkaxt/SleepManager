package com.med.sleepmanager.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

internal val FadeHeight = 14.dp

/** Keeps the focused element, and the ring around it, out of the faded edges. */
@OptIn(ExperimentalFoundationApi::class)
private class ClearOfEdges(private val margin: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val space = margin.coerceAtMost((containerSize - size).coerceAtLeast(0f) / 2f)
        val top = offset - space
        val bottom = offset + size + space
        return when {
            top >= 0f && bottom <= containerSize -> 0f
            top < 0f && bottom > containerSize -> 0f
            top < 0f -> top
            else -> bottom - containerSize
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberClearOfEdges(): BringIntoViewSpec {
    val density = LocalDensity.current
    return remember(density) { ClearOfEdges(with(density) { FadeHeight.toPx() }) }
}

/** Text that continues past the page fades out instead of being cut in half. */
@Composable
internal fun Modifier.fadingEdges(state: ScrollState): Modifier {
    val page = MaterialTheme.colorScheme.background
    return drawWithContent {
        drawContent()
        val fade = FadeHeight.toPx()
        // Fades in over the first pixels, so it never appears at once.
        val above = (state.value / fade).coerceIn(0f, 1f)
        val below = ((state.maxValue - state.value) / fade).coerceIn(0f, 1f)
        if (above > 0f) {
            drawRect(
                Brush.verticalGradient(listOf(page.copy(alpha = above), page.copy(alpha = 0f)), 0f, fade),
                size = Size(size.width, fade)
            )
        }
        if (below > 0f) {
            val top = size.height - fade
            drawRect(
                Brush.verticalGradient(listOf(page.copy(alpha = 0f), page.copy(alpha = below)), top, size.height),
                topLeft = Offset(0f, top),
                size = Size(size.width, fade)
            )
        }
    }
}
