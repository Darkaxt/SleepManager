package com.med.sleepmanager.ui.controller

import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.rules.ControllerScrollRules
import kotlinx.coroutines.launch

/** What the buttons do right now, shown at the bottom while a controller is used. */
internal enum class ControllerHint { DEFAULT, ADJUST, CHART_FOCUSED, CHART, SHOW_DETAILS, HIDE_DETAILS, TURN_ON, TURN_OFF }

/** Which kind of input is in use, and where the focus is. One per window. */
@Stable
internal class ControllerState {
    /** True after a button or D-pad press, false again after a touch. */
    var active by mutableStateOf(false)
    var hint by mutableStateOf(ControllerHint.DEFAULT)

    /** The focused text that has no action, or null when A does something. */
    var reading by mutableStateOf<Any?>(null)
        internal set

    /** True while the D-pad itself moves the focus. */
    var movingFocus = false

    /**
     * Set by the screen. When the focused element goes away, Android gives the
     * focus to the first one it finds, in the menu. The page takes it back.
     */
    var onStrayFocus: (() -> Unit)? = null

    /** Set by the screen: -1 for the previous page, 1 for the next one. */
    var onPageShift: ((Int) -> Unit)? = null

    internal var focused: LayoutCoordinates? = null

    /** What had the focus last on the page itself, not in its header or in the menu. */
    internal var lastOnPage: FocusRequester? = null

    /** False when it is no longer there, or no page element had the focus yet. */
    fun returnToPage(): Boolean =
        lastOnPage?.let { runCatching { it.requestFocus() }.getOrDefault(false) } == true

    companion object {
        fun isController(event: KeyEvent): Boolean =
            KeyEvent.isGamepadButton(event.keyCode) ||
                event.isFromSource(InputDevice.SOURCE_GAMEPAD) ||
                event.isFromSource(InputDevice.SOURCE_JOYSTICK) ||
                event.keyCode in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_CENTER
    }
}

internal val LocalController = staticCompositionLocalOf { ControllerState() }

/** False in the page header: leaving it leads back to the page. */
internal val LocalOnPage = staticCompositionLocalOf { true }

/**
 * Android goes to the closest element, which depends on sizes and scrolling.
 * When the D-pad enters this group [from] one of these sides, [enter] chooses.
 */
internal fun Modifier.onFocusEnter(from: Set<FocusDirection>, enter: () -> Unit): Modifier =
    focusProperties { onEnter = { if (requestedFocusDirection in from) enter() } }.focusGroup()

/** For the header: right never jumps up to it from the page below. */
internal fun Modifier.notEnteredSideways(): Modifier =
    focusProperties {
        onEnter = {
            if (
                requestedFocusDirection == FocusDirection.Left ||
                requestedFocusDirection == FocusDirection.Right
            ) {
                cancelFocusChange()
            }
        }
    }.focusGroup()

/** For lists side by side: up and down stay in this one, or lead to the [header]. */
internal fun Modifier.ownColumn(header: FocusRequester): Modifier =
    focusProperties {
        onExit = {
            when (requestedFocusDirection) {
                FocusDirection.Up -> header.requestFocus()
                FocusDirection.Down -> cancelFocusChange()
            }
        }
    }.focusGroup()

/** For elements side by side: up and down always lead to the [first] one. */
internal fun Modifier.entersFirst(first: FocusRequester): Modifier =
    onFocusEnter(setOf(FocusDirection.Up, FocusDirection.Down)) { first.requestFocus() }

/** On the menu and the header: [key] goes back to where the focus was on the page. */
@Composable
internal fun Modifier.returnsToPage(key: Key, orElse: () -> Boolean = { false }): Modifier {
    val controller = LocalController.current
    return onPreviewKeyEvent { event ->
        event.key == key && event.type == KeyEventType.KeyDown &&
            (controller.returnToPage() || orElse())
    }
}

/** Lets the menu and the header lead back to this element. Part of [focusRing]. */
@Composable
internal fun Modifier.rememberedOnPage(): Modifier {
    val controller = LocalController.current
    val requester = remember { FocusRequester() }
    DisposableEffect(controller) {
        onDispose { if (controller.lastOnPage === requester) controller.lastOnPage = null }
    }
    return this
        .focusRequester(requester)
        .onFocusChanged { if (it.hasFocus) controller.lastOnPage = requester }
}

/**
 * False from the moment a page changes until its first element has the focus.
 * In between, Android gives the focus to whatever it finds, which must not show.
 */
internal val LocalFocusSettled = compositionLocalOf { true }

/** Which element opened the current page, so that coming back leads to it. */
@Stable
internal class FocusMemory {
    /** False while a page opens: the focus then goes through elements nobody chose. */
    var recording = true
    var current: String? = null
    private val elements = mutableMapOf<String, FocusRequester>()
    private val openers = mutableMapOf<Any, String>()

    fun register(key: String, requester: FocusRequester) {
        elements[key] = requester
    }

    fun unregister(key: String, requester: FocusRequester) {
        if (elements[key] === requester) elements.remove(key)
    }

    /** False when the element is no longer there. */
    fun request(key: String?): Boolean =
        elements[key]?.let { runCatching { it.requestFocus() }.getOrDefault(false) } == true

    fun leave(place: Any) {
        current?.let { openers[place] = it } ?: openers.remove(place)
    }

    fun openerIn(place: Any): String? = openers.remove(place)

    fun forgetAll() = openers.clear()
}

internal val LocalFocusMemory = staticCompositionLocalOf { FocusMemory() }

/** Marks an element that opens a page: B leads back to it. */
@Composable
internal fun Modifier.returnTarget(key: String): Modifier {
    val memory = LocalFocusMemory.current
    val requester = remember { FocusRequester() }
    DisposableEffect(memory, key) {
        memory.register(key, requester)
        onDispose { memory.unregister(key, requester) }
    }
    return this
        .focusRequester(requester)
        .onFocusChanged { if (it.hasFocus && memory.recording) memory.current = key }
}

private val DefaultShape = RoundedCornerShape(16.dp)

/** A clear frame around the element that A will press. Never shown for touch. */
@Composable
internal fun Modifier.focusRing(
    shape: Shape = DefaultShape,
    /** Adds a light line inside, for elements in the color of the ring itself. */
    separated: Boolean = false,
    /** False in the menu, which leads back to the page. */
    onPage: Boolean = LocalOnPage.current
): Modifier {
    val controller = LocalController.current
    var focused by remember { mutableStateOf(false) }
    val position = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val visible = focused && controller.active && LocalFocusSettled.current
    return this
        .then(if (onPage) Modifier.rememberedOnPage() else Modifier)
        .onFocusChanged {
            focused = it.hasFocus
            if (it.hasFocus) controller.focused = position[0]
        }
        .onGloballyPositioned {
            position[0] = it
            if (focused) controller.focused = it
        }
        .then(
            if (visible) {
                Modifier
                    .border(3.dp, MaterialTheme.colorScheme.primary, shape)
                    .then(
                        if (separated) {
                            Modifier.border(6.dp, MaterialTheme.colorScheme.background, shape)
                        } else {
                            Modifier
                        }
                    )
            } else {
                Modifier
            }
        )
}

/** The same frame around a whole card, while the part of it that has the focus is [focused]. */
@Composable
internal fun Modifier.focusRingWhen(focused: Boolean, shape: Shape): Modifier {
    val controller = LocalController.current
    val position = remember { arrayOfNulls<LayoutCoordinates>(1) }
    SideEffect { if (focused) controller.focused = position[0] }
    return this
        .onGloballyPositioned {
            position[0] = it
            if (focused) controller.focused = it
        }
        .then(
            if (focused && controller.active && LocalFocusSettled.current) {
                Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape)
            } else {
                Modifier
            }
        )
}

/** Says what A does on this element, instead of "Select". Goes before the clickable. */
@Composable
internal fun Modifier.hintWhileFocused(hint: ControllerHint): Modifier {
    val controller = LocalController.current
    val current by rememberUpdatedState(hint)
    var focused by remember { mutableStateOf(false) }
    val mine = remember {
        setOf(
            ControllerHint.SHOW_DETAILS,
            ControllerHint.HIDE_DETAILS,
            ControllerHint.TURN_ON,
            ControllerHint.TURN_OFF
        )
    }
    LaunchedEffect(hint) {
        if (focused) controller.hint = hint
    }
    DisposableEffect(controller) {
        onDispose { if (focused && controller.hint in mine) controller.hint = ControllerHint.DEFAULT }
    }
    return onFocusChanged {
        if (it.hasFocus) {
            controller.hint = current
        } else if (focused && controller.hint in mine) {
            controller.hint = ControllerHint.DEFAULT
        }
        focused = it.hasFocus
    }
}

/** Lets the D-pad stop on text that has no action, so every page can be read. */
@Composable
internal fun Modifier.readable(
    shape: Shape = RoundedCornerShape(22.dp),
    separated: Boolean = false
): Modifier {
    val controller = LocalController.current
    val token = remember { Any() }
    DisposableEffect(controller) {
        onDispose { if (controller.reading === token) controller.reading = null }
    }
    if (!controller.active) return this
    return focusRing(shape, separated)
        .onFocusChanged {
            if (it.isFocused) {
                controller.reading = token
            } else if (controller.reading === token) {
                controller.reading = null
            }
        }
        .focusable()
}

/**
 * Scrolls through focused content taller than the screen before the focus
 * moves on, and keeps scrolling when there is nothing left to focus. Close
 * to the top or the bottom, it goes all the way instead of leaving a sliver.
 */
@Composable
internal fun Modifier.controllerScroll(state: ScrollState): Modifier {
    val controller = LocalController.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val viewport = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val margin = 24f

    fun direction(key: Key): Int =
        when (key) {
            Key.DirectionDown -> 1
            Key.DirectionUp -> -1
            else -> 0
        }

    fun scroll(distance: Float) {
        scope.launch { state.animateScrollBy(distance) }
    }

    fun settleAtEdge(direction: Int) {
        scope.launch {
            withFrameNanos { }
            val page = viewport[0]?.takeIf { it.isAttached } ?: return@launch
            val item = controller.focused?.takeIf { it.isAttached } ?: return@launch
            val top = page.localPositionOf(item, Offset.Zero).y + state.value
            ControllerScrollRules.edgeTarget(
                direction = direction,
                itemTop = top,
                itemBottom = top + item.size.height,
                viewport = page.size.height.toFloat(),
                scroll = state.value,
                maxScroll = state.maxValue
            )?.let { state.animateScrollTo(it) }
        }
    }

    return this
        .onGloballyPositioned { viewport[0] = it }
        .onPreviewKeyEvent { event ->
            val direction = direction(event.key)
            val page = viewport[0]?.takeIf { it.isAttached }
            val item = controller.focused?.takeIf { it.isAttached }
            if (
                direction == 0 || event.type != KeyEventType.KeyDown ||
                page == null || item == null
            ) {
                return@onPreviewKeyEvent false
            }
            val top = page.localPositionOf(item, Offset.Zero).y
            val bottom = top + item.size.height
            val height = page.size.height.toFloat()
            val step = height * 0.7f
            when {
                direction > 0 && bottom > height + margin && state.canScrollForward -> {
                    scroll(minOf(bottom - height + margin, step))
                    true
                }
                direction < 0 && top < -margin && state.canScrollBackward -> {
                    scroll(-minOf(-top + margin, step))
                    true
                }
                else -> false
            }
        }
        .onKeyEvent { event ->
            val direction = direction(event.key)
            if (direction == 0 || event.type != KeyEventType.KeyDown) return@onKeyEvent false
            val canScroll = if (direction > 0) state.canScrollForward else state.canScrollBackward
            val moved =
                focusManager.moveFocus(
                    if (direction > 0) FocusDirection.Down else FocusDirection.Up
                )
            if (moved) {
                settleAtEdge(direction)
            } else if (canScroll) {
                scroll(direction * (viewport[0]?.size?.height ?: 0) * 0.5f)
            }
            moved || canScroll
        }
}
