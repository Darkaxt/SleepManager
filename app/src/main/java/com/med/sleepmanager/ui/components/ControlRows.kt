package com.med.sleepmanager.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.ui.controller.ControllerHint
import com.med.sleepmanager.ui.controller.LocalController
import com.med.sleepmanager.ui.controller.entersFirst
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.hintWhileFocused
import com.med.sleepmanager.ui.controller.returnTarget
import com.med.sleepmanager.ui.feedbackChange
import com.med.sleepmanager.ui.feedbackClick

internal val CardShape = RoundedCornerShape(22.dp)
private val RowShape = RoundedCornerShape(16.dp)
private val SegmentShape = RoundedCornerShape(11.dp)
private val RowMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
private val NoMargin = PaddingValues(0.dp)

/** A row that is a card of its own takes the shape and the room of the card. */
private fun rowShape(whole: Boolean) = if (whole) CardShape else RowShape

private fun rowMargin(whole: Boolean) = if (whole) NoMargin else RowMargin

private fun rowPadding(whole: Boolean) =
    if (whole) {
        PaddingValues(horizontal = 18.dp, vertical = 11.dp)
    } else {
        PaddingValues(horizontal = 12.dp, vertical = 7.dp)
    }

/** One option per card. What depends on the option goes below it, in the same card. */
@Composable
internal fun ToggleCard(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    status: LiveStatus? = null,
    content: (@Composable () -> Unit)? = null
) {
    SettingsCard(modifier) {
        ToggleRow(
            title = title,
            subtitle = subtitle,
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (content == null) Modifier else Modifier.padding(top = 4.dp),
            icon = icon,
            enabled = enabled,
            status = status,
            whole = content == null
        )
        if (content != null) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
            content()
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** A card that opens another page. */
@Composable
internal fun LinkCard(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    /** Leaves the app: a page of Android or a web site. */
    external: Boolean = false,
    returnKey: String = title
) {
    SettingsCard(modifier) {
        LinkRow(
            title = title,
            subtitle = subtitle,
            onClick = onClick,
            icon = icon,
            whole = true,
            external = external,
            returnKey = returnKey
        )
    }
}

/** A card that does something at once. The whole card is the button. */
@Composable
internal fun ActionCard(
    title: String,
    subtitle: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null
) {
    SettingsCard(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .focusRing(CardShape)
                .clip(CardShape)
                .clickable(role = Role.Button, onClick = feedbackClick(onClick))
                .heightIn(min = 64.dp)
                .padding(rowPadding(whole = true)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (icon != null) RowIcon(icon, true)
            RowText(title, subtitle, true, Modifier.weight(1f))
            Text(
                action,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** One option: the whole row reacts to a finger and to the A button. */
@Composable
internal fun ToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    status: LiveStatus? = null,
    whole: Boolean = false
) {
    val description = stringResource(R.string.toggle_content_description, title)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(rowMargin(whole))
            .focusRing(rowShape(whole))
            .hintWhileFocused(if (checked) ControllerHint.TURN_OFF else ControllerHint.TURN_ON)
            .clip(rowShape(whole))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = feedbackChange(onCheckedChange)
            )
            .heightIn(min = if (whole) 64.dp else 56.dp)
            .padding(rowPadding(whole)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (icon != null) RowIcon(icon, enabled)
        RowText(title, subtitle, enabled, Modifier.weight(1f), status)
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = description }
        )
    }
}

/** Opens another page or a list. */
@Composable
internal fun LinkRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    emphasized: Boolean = false,
    whole: Boolean = false,
    external: Boolean = false,
    returnKey: String = title
) {
    Row(
        modifier = modifier
            .returnTarget(returnKey)
            .fillMaxWidth()
            .padding(rowMargin(whole))
            .focusRing(rowShape(whole))
            .clip(rowShape(whole))
            .clickable(role = Role.Button, onClick = feedbackClick(onClick))
            .heightIn(min = if (whole) 64.dp else 48.dp)
            .padding(rowPadding(whole)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (icon != null) RowIcon(icon, true)
        if (emphasized) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            RowText(title, subtitle, true, Modifier.weight(1f))
        }
        Icon(
            painterResource(if (external) R.drawable.ic_external else R.drawable.ic_chevron),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * A value changed step by step: − and + for a finger, left and right for a
 * controller. The two buttons are not separate stops for the D-pad.
 */
@Composable
internal fun StepperRow(
    title: String,
    subtitle: String?,
    value: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "stepper",
    whole: Boolean = false
) {
    val controller = LocalController.current
    val step = feedbackChange(onStep)
    DisposableEffect(controller) {
        onDispose {
            if (controller.hint == ControllerHint.ADJUST) controller.hint = ControllerHint.DEFAULT
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(rowMargin(whole))
            .focusRing(rowShape(whole))
            .onFocusChanged {
                if (it.isFocused) {
                    controller.hint = ControllerHint.ADJUST
                } else if (controller.hint == ControllerHint.ADJUST) {
                    controller.hint = ControllerHint.DEFAULT
                }
            }
            .onPreviewKeyEvent { event ->
                val direction =
                    when (event.key) {
                        Key.DirectionLeft -> -1
                        Key.DirectionRight -> 1
                        else -> return@onPreviewKeyEvent false
                    }
                val possible = if (direction < 0) canDecrease else canIncrease
                if (event.type == KeyEventType.KeyDown) {
                    // At the end, a new press leaves the row like on any other;
                    // holding the button down to get there does not.
                    if (!possible && event.nativeKeyEvent.repeatCount == 0) {
                        return@onPreviewKeyEvent false
                    }
                    if (possible) step(direction)
                }
                true
            }
            .focusable()
            .heightIn(min = if (whole) 64.dp else 56.dp)
            .padding(
                start = if (whole) 18.dp else 12.dp,
                end = if (whole) 12.dp else 6.dp,
                top = if (whole) 9.dp else 5.dp,
                bottom = if (whole) 9.dp else 5.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RowText(title, subtitle, true, Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StepButton(
                "−",
                stringResource(R.string.stepper_less, title),
                canDecrease,
                Modifier.testTag("${tag}_decrease")
            ) { step(-1) }
            Text(
                value,
                modifier = Modifier.widthIn(min = 72.dp).testTag("${tag}_value"),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            StepButton(
                "+",
                stringResource(R.string.stepper_more, title),
                canIncrease,
                Modifier.testTag("${tag}_increase")
            ) { step(1) }
        }
    }
}

@Composable
private fun StepButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .focusProperties { canFocus = false }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(
            symbol,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun RowIcon(@DrawableRes icon: Int, enabled: Boolean) {
    Icon(
        painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.5f)
    )
}

@Composable
private fun RowText(
    title: String,
    subtitle: String?,
    enabled: Boolean,
    modifier: Modifier,
    status: LiveStatus? = null
) {
    val alpha = if (enabled) 1f else 0.55f
    Column(modifier) {
        TitleWithStatus(status) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
            )
        }
        if (subtitle != null) {
            Text(
                subtitle,
                // Balances two lines, instead of leaving one word alone.
                style = MaterialTheme.typography.labelLarge.copy(lineBreak = LineBreak.Heading),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)
            )
        }
    }
}

/** The state follows the title, or goes below it when there is no room. */
@Composable
internal fun TitleWithStatus(status: LiveStatus?, title: @Composable () -> Unit) {
    if (status == null) {
        title()
    } else {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            title()
            LiveStateLabel(status)
        }
    }
}

/** A small button that does something at once, next to the text it is about. */
@Composable
internal fun SmallButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ButtonColors = ButtonDefaults.buttonColors()
) {
    Box(modifier.focusRing(CircleShape).padding(5.dp)) {
        Button(onClick = feedbackClick(onClick), colors = colors) {
            Text(text, fontWeight = FontWeight.SemiBold)
        }
    }
}

internal class Segment<T>(
    val value: T,
    val label: String,
    val tag: String,
    val description: String = label
)

/** One choice among a few, all visible at once. */
@Composable
internal fun <T> SegmentedSelector(
    segments: List<Segment<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 42.dp
) {
    val colors = MaterialTheme.colorScheme
    val first = remember { FocusRequester() }
    Row(
        modifier = modifier
            .entersFirst(first)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerHighest)
            .padding(3.dp)
            .height(IntrinsicSize.Min)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        segments.forEachIndexed { index, segment ->
            val chosen = segment.value == selected
            Box(
                modifier = Modifier
                    .then(if (index == 0) Modifier.focusRequester(first) else Modifier)
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag(segment.tag)
                    .focusRing(SegmentShape, separated = chosen)
                    .clip(SegmentShape)
                    .background(if (chosen) colors.primary else Color.Transparent)
                    .selectable(
                        selected = chosen,
                        role = Role.RadioButton,
                        onClick = feedbackClick { onSelect(segment.value) }
                    )
                    .semantics { contentDescription = segment.description }
                    .heightIn(min = minHeight)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    segment.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (chosen) colors.onPrimary else colors.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** The one action that matters most on a page. */
@Composable
internal fun MainButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ButtonColors = ButtonDefaults.buttonColors()
) {
    // The gap keeps the ring visible around a button of the same color.
    Box(modifier.focusRing(RoundedCornerShape(32.dp)).padding(6.dp)) {
        Button(
            onClick = feedbackClick(onClick),
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            colors = colors
        ) {
            Text(
                text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Box(
        modifier = modifier
            .focusRing(CircleShape)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = feedbackClick(onClick))
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
            textAlign = TextAlign.Center
        )
    }
}
