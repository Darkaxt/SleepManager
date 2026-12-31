package com.med.sleepmanager.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.ui.AppSection
import com.med.sleepmanager.ui.controller.ControllerHint
import com.med.sleepmanager.ui.controller.LocalController
import com.med.sleepmanager.ui.controller.LocalFocusSettled
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.returnsToPage
import com.med.sleepmanager.ui.feedbackClick
import com.med.sleepmanager.ui.iconRes
import com.med.sleepmanager.ui.labelRes
import com.med.sleepmanager.ui.theme.navigationLabel

private val ItemShape = RoundedCornerShape(16.dp)

private val SideMargins = 14.dp

/** Wider only for a larger Android font size, so that no page name is cut. */
@Composable
private fun sideItemWidth(): Dp {
    val label = navigationLabel.fontSize
    val size = with(LocalDensity.current) { label.toDp() }
    return (size * 3.6f + 8.dp).coerceAtLeast(70.dp)
}

@Composable
internal fun sideNavigationWidth(): Dp = sideItemWidth() + SideMargins

private const val HINTS_MS = 220

@Composable
internal fun SideNavigation(
    current: AppSection,
    /** False while a page opens, so the focus never passes through the menu. */
    focusable: Boolean,
    onSelect: (AppSection) -> Unit,
    /** Gives the focus to the page when nothing on it had the focus before. */
    onEnterPage: () -> Boolean
) {
    val currentItem = remember { FocusRequester() }
    val itemWidth = sideItemWidth()
    Column(
        modifier = Modifier
            .testTag("side_navigation")
            .returnsToPage(Key.DirectionRight, onEnterPage)
            .entersOn(currentItem)
            // The color goes up behind the status bar; only the items avoid it.
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
            )
            .width(itemWidth + SideMargins)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppSection.entries.forEach { section ->
            NavigationItem(
                section = section,
                selected = section == current,
                focusable = focusable,
                onSelect = onSelect,
                modifier = Modifier
                    .then(if (section == current) Modifier.focusRequester(currentItem) else Modifier)
                    .width(itemWidth)
                    .heightIn(min = 58.dp)
            )
        }
    }
}

@Composable
internal fun BottomNavigation(
    current: AppSection,
    focusable: Boolean,
    onSelect: (AppSection) -> Unit,
    /** Gives the focus to the page when nothing on it had the focus before. */
    onEnterPage: () -> Boolean
) {
    val controller = LocalController.current
    val currentItem = remember { FocusRequester() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bottom_navigation")
            .returnsToPage(Key.DirectionUp, onEnterPage)
            .entersOn(currentItem)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (controller.active) ButtonBadge(ControllerButton.L1)
        AppSection.entries.forEach { section ->
            NavigationItem(
                section = section,
                selected = section == current,
                focusable = focusable,
                onSelect = onSelect,
                modifier = Modifier
                    .then(if (section == current) Modifier.focusRequester(currentItem) else Modifier)
                    .weight(1f)
                    .heightIn(min = 52.dp)
            )
        }
        if (controller.active) ButtonBadge(ControllerButton.R1)
    }
}

/** From the page, the D-pad arrives on the current tab, not on the nearest one. */
private fun Modifier.entersOn(item: FocusRequester): Modifier =
    focusProperties { onEnter = { item.requestFocus() } }.focusGroup()

@Composable
private fun NavigationItem(
    section: AppSection,
    selected: Boolean,
    focusable: Boolean,
    onSelect: (AppSection) -> Unit,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val content = if (selected) colors.onPrimary else colors.onSurfaceVariant
    val action = feedbackClick { onSelect(section) }
    val controller = LocalController.current
    Column(
        modifier = modifier
            .testTag("nav_${section.name.lowercase()}")
            .onFocusChanged {
                if (it.hasFocus && controller.active && !controller.movingFocus) {
                    controller.onStrayFocus?.invoke()
                }
            }
            // The gap keeps the ring visible around the selected page.
            .focusRing(ItemShape, onPage = false)
            .focusProperties { canFocus = focusable }
            .padding(4.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) colors.primary else colors.surfaceContainerLow)
            .selectable(selected = selected, role = Role.Tab, onClick = action)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Icon(
            painterResource(section.iconRes),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = content
        )
        Text(
            stringResource(section.labelRes),
            style = navigationLabel,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** What the buttons do here. Slides in when a controller is used, and out on touch. */
@Composable
internal fun ControllerHints(showPages: Boolean) {
    AnimatedVisibility(
        visible = LocalController.current.active,
        enter = expandVertically(tween(HINTS_MS), Alignment.Top) + fadeIn(tween(HINTS_MS)),
        exit = shrinkVertically(tween(HINTS_MS), Alignment.Top) + fadeOut(tween(HINTS_MS))
    ) {
        HintRow(showPages)
    }
}

@Composable
private fun HintRow(showPages: Boolean) {
    val controller = LocalController.current
    // During a page change, or on the way out, the buttons keep saying what they said before.
    val shown = remember { ShownHint() }
    if (controller.active && LocalFocusSettled.current) {
        shown.hint = controller.hint
        shown.canSelect = controller.reading == null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .testTag("controller_hints"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.End)
    ) {
        val back = R.string.hint_back
        when (shown.hint) {
            ControllerHint.DEFAULT -> {
                // Text that can only be read has nothing to select.
                if (shown.canSelect) Hint(R.string.hint_select, ControllerButton.A)
                Hint(back, ControllerButton.B)
            }
            ControllerHint.ADJUST -> {
                Hint(R.string.hint_change, ControllerButton.LEFT_RIGHT)
                Hint(back, ControllerButton.B)
            }
            ControllerHint.CHART_FOCUSED -> {
                Hint(R.string.hint_explore_chart, ControllerButton.A)
                Hint(back, ControllerButton.B)
            }
            ControllerHint.SHOW_DETAILS -> {
                Hint(R.string.hint_show_details, ControllerButton.A)
                Hint(back, ControllerButton.B)
            }
            ControllerHint.HIDE_DETAILS -> {
                Hint(R.string.hint_hide_details, ControllerButton.A)
                Hint(back, ControllerButton.B)
            }
            ControllerHint.TURN_ON -> {
                Hint(R.string.hint_turn_on, ControllerButton.A)
                Hint(back, ControllerButton.B)
            }
            ControllerHint.TURN_OFF -> {
                Hint(R.string.hint_turn_off, ControllerButton.A)
                Hint(back, ControllerButton.B)
            }
            ControllerHint.CHART -> {
                Hint(R.string.hint_move_in_time, ControllerButton.LEFT_RIGHT)
                Hint(R.string.hint_leave_chart, ControllerButton.B)
            }
        }
        if (showPages && shown.hint != ControllerHint.CHART) {
            Hint(R.string.hint_change_page, ControllerButton.L1, ControllerButton.R1)
        }
    }
}

private class ShownHint {
    var hint = ControllerHint.DEFAULT
    var canSelect = false
}

@Composable
private fun Hint(@StringRes text: Int, vararg buttons: ControllerButton) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        buttons.forEach { ButtonBadge(it) }
        Text(
            stringResource(text),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/** Drawn like the real buttons: round A and B, shoulder-shaped L1 and R1. */
private enum class ControllerButton(val label: String, val shape: Shape) {
    A("A", CircleShape),
    B("B", CircleShape),
    L1("L1", RoundedCornerShape(topStart = 11.dp, topEnd = 4.dp, bottomEnd = 4.dp, bottomStart = 4.dp)),
    R1("R1", RoundedCornerShape(topStart = 4.dp, topEnd = 11.dp, bottomEnd = 4.dp, bottomStart = 4.dp)),
    LEFT_RIGHT("", CircleShape)
}

@Composable
private fun ButtonBadge(button: ControllerButton) {
    val colors = MaterialTheme.colorScheme
    if (button == ControllerButton.LEFT_RIGHT) {
        Icon(
            painterResource(R.drawable.ic_dpad_horizontal),
            contentDescription = null,
            modifier = Modifier.size(26.dp),
            tint = colors.onSurface
        )
        return
    }
    val round = button.shape == CircleShape
    Box(
        modifier = Modifier
            .then(if (round) Modifier.size(24.dp) else Modifier.height(22.dp).widthIn(min = 30.dp))
            .border(1.5.dp, colors.onSurfaceVariant, button.shape)
            .background(colors.surfaceContainerLowest, button.shape)
            .padding(horizontal = if (round) 0.dp else 6.dp),
        contentAlignment = Alignment.Center
    ) {
        // Drawn on a button of a fixed size, so it does not follow the font size.
        val size = with(LocalDensity.current) { 12.dp.toSp() }
        Text(
            button.label,
            fontSize = size,
            lineHeight = size,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface
        )
    }
}
