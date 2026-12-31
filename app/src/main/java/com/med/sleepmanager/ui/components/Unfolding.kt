package com.med.sleepmanager.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.rules.UnfoldScrollRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val UNFOLD_MS = 260

/** The page around the current content, for what has to move it. */
internal class PageScroll(val state: ScrollState) {
    var viewport: LayoutCoordinates? = null
}

internal val LocalPageScroll = staticCompositionLocalOf<PageScroll?> { null }

/** A card that opens on the spot. Its height changes smoothly and the page keeps it in view. */
internal class Unfolding(
    private val page: PageScroll?,
    private val scope: CoroutineScope,
    private val margin: Float
) {
    private var card: LayoutCoordinates? = null

    /** Goes on the whole card, title included. */
    val modifier = Modifier.onGloballyPositioned { card = it }

    /** To call when the card starts to open or close. */
    fun follow(opening: Boolean) {
        val page = page ?: return
        scope.launch {
            // A finger on the page takes over and ends this.
            page.state.scroll {
                val start = position(page) ?: return@scroll
                val above = UnfoldScrollRules.hiddenAbove(start.top, margin)
                val below = UnfoldScrollRules.hiddenBelow(start.bottom, start.viewport, margin)
                fun step(progress: Float) {
                    val now = position(page) ?: return
                    scrollBy(
                        UnfoldScrollRules.step(
                            top = now.top,
                            bottom = now.bottom,
                            viewport = now.viewport,
                            margin = margin,
                            opening = opening,
                            hiddenAbove = above,
                            hiddenBelow = below,
                            progress = progress
                        )
                    )
                }
                animate(0f, 1f, animationSpec = tween(UNFOLD_MS, easing = FastOutSlowInEasing)) { value, _ ->
                    step(value)
                }
                // The last heights are only known once they are on the screen.
                repeat(3) {
                    withFrameNanos { }
                    step(1f)
                }
            }
        }
    }

    private class Position(val top: Float, val bottom: Float, val viewport: Float)

    private fun position(page: PageScroll): Position? {
        val viewport = page.viewport?.takeIf { it.isAttached } ?: return null
        val card = card?.takeIf { it.isAttached } ?: return null
        val top = viewport.localPositionOf(card, Offset.Zero).y
        return Position(top, top + card.size.height, viewport.size.height.toFloat())
    }
}

@Composable
internal fun rememberUnfolding(): Unfolding {
    val page = LocalPageScroll.current
    val scope = rememberCoroutineScope()
    val margin = with(LocalDensity.current) { FadeHeight.toPx() }
    return remember(page, scope, margin) { Unfolding(page, scope, margin) }
}

/** What appears under the title. Spacing goes inside [content], or it would vanish at once. */
@Composable
internal fun UnfoldingContent(open: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = open,
        enter = expandVertically(tween(UNFOLD_MS, easing = FastOutSlowInEasing), Alignment.Top) +
            fadeIn(tween(UNFOLD_MS)),
        exit = shrinkVertically(tween(UNFOLD_MS, easing = FastOutSlowInEasing), Alignment.Top) +
            fadeOut(tween(UNFOLD_MS))
    ) {
        content()
    }
}

/** Points down when closed and up when open. */
@Composable
internal fun UnfoldingChevron(open: Boolean, tint: Color) {
    val angle by animateFloatAsState(if (open) 270f else 90f, tween(UNFOLD_MS), label = "chevron")
    Icon(
        painterResource(R.drawable.ic_chevron),
        contentDescription = null,
        modifier = Modifier.size(20.dp).rotate(angle),
        tint = tint
    )
}
