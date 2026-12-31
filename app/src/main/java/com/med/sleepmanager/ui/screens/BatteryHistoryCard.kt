package com.med.sleepmanager.ui.screens

import android.content.Context
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.med.sleepmanager.R
import com.med.sleepmanager.history.BehaviorHistoryChart
import com.med.sleepmanager.history.BehaviorHistoryChartBuilder
import com.med.sleepmanager.history.BehaviorHistoryRecorder
import com.med.sleepmanager.history.BehaviorHistoryStore
import com.med.sleepmanager.history.BehaviorSession
import com.med.sleepmanager.history.BehaviorSessionEnd
import com.med.sleepmanager.history.BehaviorState
import com.med.sleepmanager.history.BehaviorTimeline
import com.med.sleepmanager.history.HistoryActivitySpan
import com.med.sleepmanager.history.HistoryRange
import com.med.sleepmanager.history.HistorySpan
import com.med.sleepmanager.rules.AxisLabelRules
import com.med.sleepmanager.ui.components.Segment
import com.med.sleepmanager.ui.components.SegmentedSelector
import com.med.sleepmanager.ui.controller.ControllerHint
import com.med.sleepmanager.ui.controller.LocalController
import com.med.sleepmanager.ui.controller.onFocusEnter
import com.med.sleepmanager.ui.controller.rememberedOnPage
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** A time of day, as the device shows it. */
private typealias Clock = (Long) -> String

/** Charging is green, in the curve and in the legend. Nothing else is. */
private val ChargingColor = Color(0xFF3B9562)
private val ChargingColorDark = Color(0xFF7FCF9F)

private val BatteryAreaHeight = 100.dp
private val BandGap = 8.dp
private val BandHeight = 12.dp
private val AxisHeight = 20.dp
private val ChartHeight = BatteryAreaHeight + BandGap + BandHeight + AxisHeight

/** Even a very short period stays visible once selected. */
private val MinSelectionWidth = 8.dp

private const val RELOAD_INTERVAL_MS = 60_000L

/**
 * Seven-day battery and awake/standby history recorded by
 * BehaviorHistoryRecorder. The journal is read on an I/O thread; the chart
 * itself is drawn from an immutable [BehaviorHistoryChart].
 */
@Composable
internal fun BatteryHistoryCard(wide: Boolean) {
    val context = LocalContext.current
    // Follows the 12 or 24-hour choice made in the Android settings.
    val clock = remember(context) {
        val format = android.text.format.DateFormat.getTimeFormat(context)
        val clock: Clock = { timeMs -> format.format(Date(timeMs)) }
        clock
    }
    var range by rememberSaveable { mutableStateOf(HistoryRange.DAY) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val loaded by produceState<LoadedHistory?>(initialValue = null, context, lifecycle) {
        // Nothing is read behind another app; coming back or waking reads at once.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val shown = BehaviorHistoryStore.changes.value
                value = withContext(Dispatchers.IO) { loadHistory(context) }
                withTimeoutOrNull(RELOAD_INTERVAL_MS) {
                    BehaviorHistoryStore.changes.first { it != shown }
                }
            }
        }
    }
    val window = remember(loaded, range) { loaded?.let { historyWindow(it, range) } }
    val chart = remember(loaded, window) {
        if (loaded == null || window == null) {
            null
        } else {
            BehaviorHistoryChartBuilder.build(
                sessions = loaded!!.sessions,
                fromMs = window.fromMs,
                toMs = window.toMs
            )
        }
    }
    var selectedStartMs by remember(range) { mutableStateOf<Long?>(null) }
    var exploring by remember { mutableStateOf(false) }
    // The focus is on the chart, but the card is one thing: the frame goes
    // around it, and the whole of it comes into view.
    var focused by remember { mutableStateOf(false) }
    val whole = remember { BringIntoViewRequester() }
    LaunchedEffect(focused, exploring) {
        if (focused) {
            withFrameNanos { }
            whole.bringIntoView()
        }
    }

    val rangeFocus = remember { FocusRequester() }
    StatsCard(
        title = stringResource(R.string.history_title),
        modifier = Modifier
            // The choice of range is on the title line, off to the side.
            .onFocusEnter(setOf(FocusDirection.Down)) { rangeFocus.requestFocus() }
            .testTag("history_card")
            .bringIntoViewRequester(whole),
        readable = false,
        ringed = focused,
        compact = true,
        action =
            if (wide) {
                { HistoryRangeSelector(range, { range = it }, Modifier.focusRequester(rangeFocus).width(240.dp)) }
            } else {
                null
            }
    ) {
        if (!wide) HistoryRangeSelector(range, { range = it }, Modifier.focusRequester(rangeFocus).fillMaxWidth())

        when {
            chart == null -> Box(Modifier.fillMaxWidth().height(ChartHeight))
            chart.isEmpty -> Text(
                stringResource(R.string.history_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> {
                val selected = chart.activity.firstOrNull {
                    it.session.startedAt == selectedStartMs
                } ?: chart.activity.last()

                HistorySelectionDetails(chart = chart, selected = selected, clock = clock)
                HistoryChart(
                    chart = chart,
                    clock = clock,
                    selected = selected,
                    exploring = exploring,
                    onExploringChange = { exploring = it },
                    onFocusChange = { focused = it },
                    contentDescription = stringResource(
                        R.string.history_chart_content_description,
                        stringResource(
                            if (range == HistoryRange.DAY) {
                                R.string.history_range_day
                            } else {
                                R.string.history_range_week
                            }
                        ),
                        historySummary(chart)
                    ),
                    onSelect = { selectedStartMs = it.session.startedAt }
                )
                HistoryLegend(chart)
            }
        }
    }
}

private class LoadedHistory(
    val sessions: List<BehaviorSession>,
    val loadedAtMs: Long
)

/**
 * The visible time window. While history is younger than the selected range
 * (fresh install or update), the chart zooms onto what was recorded instead
 * of showing an almost empty day or week.
 */
private class HistoryWindow(val fromMs: Long, val toMs: Long)

private const val FRAME_PADDING_MS = 10L * 60 * 1000
private const val MIN_WINDOW_MS = 60L * 60 * 1000

private fun historyWindow(loaded: LoadedHistory, range: HistoryRange): HistoryWindow {
    val to = loaded.loadedAtMs
    val rangeStart = to - range.durationMs
    val firstRecorded = loaded.sessions.minOfOrNull { it.startedAt }
    // Only zoom when history covers clearly less than the range (< 90 %).
    if (firstRecorded == null || to - firstRecorded >= range.durationMs * 9 / 10) {
        return HistoryWindow(rangeStart, to)
    }
    val from = minOf(firstRecorded - FRAME_PADDING_MS, to - MIN_WINDOW_MS)
        .coerceAtLeast(rangeStart)
    return HistoryWindow(from, to)
}

private fun loadHistory(context: Context): LoadedHistory {
    val now = System.currentTimeMillis()
    val sessions = runCatching {
        BehaviorTimeline.build(
            observations = BehaviorHistoryStore.observations(context),
            activeRunId = BehaviorHistoryRecorder.activeRunId,
            nowWallTimeMs = now,
            nowElapsedTimeMs = SystemClock.elapsedRealtime()
        )
    }.getOrDefault(emptyList())
    return LoadedHistory(sessions, now)
}

@Composable
private fun HistoryRangeSelector(
    range: HistoryRange,
    onRangeChange: (HistoryRange) -> Unit,
    modifier: Modifier
) {
    SegmentedSelector(
        segments =
            listOf(
                HistoryRange.DAY to R.string.history_range_day,
                HistoryRange.WEEK to R.string.history_range_week
            ).map { (option, label) ->
                Segment(
                    value = option,
                    label = stringResource(label),
                    tag = "history_range_${option.name.lowercase(Locale.US)}"
                )
            },
        selected = range,
        onSelect = onRangeChange,
        modifier = modifier,
        minHeight = 34.dp
    )
}

@Composable
private fun historySummary(chart: BehaviorHistoryChart): String {
    val standbyHours = chart.standbyMs / 3_600_000L
    val standby = stringResource(
        R.string.history_summary_standby,
        if (standbyHours >= 24) {
            // Same "5d 7h" style as the standby estimate elsewhere in Stats.
            stringResource(R.string.stats_days_hours, (standbyHours / 24).toInt(), (standbyHours % 24).toInt())
        } else {
            formatSleepSessionDuration(chart.standbyMs)
        }
    )
    val drain = chart.averageStandbyDrainPerHour?.let {
        stringResource(
            R.string.history_summary_average_drain,
            stringResource(R.string.stats_percent_per_hour_value, formatPercentTwoDecimals(it))
        )
    }
    val falseWakes = when (chart.protectedWakeCount) {
        0 -> null
        1 -> stringResource(R.string.history_summary_false_wakes_singular)
        else -> stringResource(R.string.history_summary_false_wakes_plural, chart.protectedWakeCount)
    }
    return listOfNotNull(standby, drain, falseWakes).joinToString(" · ")
}

@Composable
private fun HistoryChart(
    chart: BehaviorHistoryChart,
    clock: Clock,
    selected: HistoryActivitySpan,
    exploring: Boolean,
    onExploringChange: (Boolean) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    contentDescription: String,
    onSelect: (HistoryActivitySpan) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.onSurfaceVariant)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val gutterPx = remember(labelStyle, density) {
        textMeasurer.measure("100%", labelStyle).size.width + with(density) { 10.dp.toPx() }
    }
    val haptics = LocalHapticFeedback.current
    val controller = LocalController.current
    // With a controller, A enters the chart and B leaves it, so moving down
    // the page never gets stuck in here.
    fun explore(active: Boolean) {
        onExploringChange(active)
        controller.hint = if (active) ControllerHint.CHART else ControllerHint.CHART_FOCUSED
    }
    fun leave() {
        onExploringChange(false)
        if (controller.hint == ControllerHint.CHART || controller.hint == ControllerHint.CHART_FOCUSED) {
            controller.hint = ControllerHint.DEFAULT
        }
    }
    BackHandler(enabled = exploring) { explore(false) }
    DisposableEffect(Unit) { onDispose { leave() } }
    // With a short history, both ranges give an equal chart: the gestures below
    // are then kept as they are, and must still reach the current selection.
    val select by rememberUpdatedState(onSelect)
    var scrubX by remember(chart) { mutableStateOf<Float?>(null) }
    val axisLabels = remember(chart.fromMs, chart.toMs) {
        axisTicks(chart.fromMs, chart.toMs, clock)
    }

    val primary = colors.primary
    val asleep = asleepColor()
    val charging = chargingColor()
    val notRecorded = colors.onSurfaceVariant.copy(alpha = 0.35f)
    val marker = colors.onSurface.copy(alpha = 0.75f)
    val grid = colors.outlineVariant.copy(alpha = 0.7f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_chart")
            .semantics { this.contentDescription = contentDescription }
            .rememberedOnPage()
            .onFocusChanged {
                onFocusChange(it.isFocused)
                if (it.isFocused) {
                    if (!exploring) controller.hint = ControllerHint.CHART_FOCUSED
                } else {
                    leave()
                }
            }
            .onPreviewKeyEvent { event ->
                val pressed = event.type == KeyEventType.KeyDown
                when (event.key) {
                    Key.DirectionCenter, Key.Enter -> {
                        if (pressed) explore(!exploring)
                        true
                    }
                    Key.DirectionLeft, Key.DirectionRight -> {
                        if (exploring && pressed) {
                            val step = if (event.key == Key.DirectionLeft) -1 else 1
                            val index =
                                chart.activity.indexOfFirst {
                                    it.session.startedAt == selected.session.startedAt
                                }
                            chart.activity.getOrNull(index + step)?.let(onSelect)
                        }
                        exploring
                    }
                    Key.DirectionUp, Key.DirectionDown -> exploring
                    else -> false
                }
            }
            .focusable()
            .height(ChartHeight)
            .pointerInput(chart, gutterPx) {
                detectTapGestures { position ->
                    chart.activityAtX(position.x, gutterPx, size.width.toFloat())?.let { select(it) }
                }
            }
            // Slide a finger sideways to scrub through periods. Vertical
            // drags are left to the page, which keeps scrolling normally.
            .pointerInput(chart, gutterPx) {
                var lastStart: Long? = null
                fun scrubTo(x: Float) {
                    val clamped = x.coerceIn(gutterPx, size.width.toFloat())
                    scrubX = clamped
                    chart.activityAtX(clamped, gutterPx, size.width.toFloat())?.let { span ->
                        if (span.session.startedAt != lastStart) {
                            if (lastStart != null) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            lastStart = span.session.startedAt
                            select(span)
                        }
                    }
                }
                detectHorizontalDragGestures(
                    onDragStart = { offset -> lastStart = null; scrubTo(offset.x) },
                    onDragEnd = { scrubX = null },
                    onDragCancel = { scrubX = null },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        scrubTo(change.position.x)
                    }
                )
            }
    ) {
        val plotLeft = gutterPx
        val plotRight = size.width
        val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
        val duration = (chart.toMs - chart.fromMs).coerceAtLeast(1L).toFloat()
        fun x(timeMs: Long): Float =
            (plotLeft + (timeMs - chart.fromMs) / duration * plotWidth).coerceIn(plotLeft, plotRight)

        // Half a label above the top line, so "100%" is never cut.
        val areaTop = maxOf(6.dp.toPx(), textMeasurer.measure("100%", labelStyle).size.height / 2f)
        val areaBottom = BatteryAreaHeight.toPx()
        fun y(percent: Double): Float =
            areaBottom - (percent.coerceIn(0.0, 100.0) / 100.0).toFloat() * (areaBottom - areaTop)
        val bandTop = areaBottom + BandGap.toPx()
        val bandBottom = bandTop + BandHeight.toPx()

        // The selected period, behind everything else.
        val selectedCenter = (x(selected.span.startMs) + x(selected.span.endMs)) / 2
        val selectedWidth =
            maxOf(x(selected.span.endMs) - x(selected.span.startMs), MinSelectionWidth.toPx())
        val selectionTopLeft =
            Offset(
                (selectedCenter - selectedWidth / 2)
                    .coerceIn(plotLeft, (plotRight - selectedWidth).coerceAtLeast(plotLeft)),
                0f
            )
        val selectionSize = Size(selectedWidth, bandBottom + 4.dp.toPx())
        val selectionCorner = CornerRadius(8.dp.toPx().coerceAtMost(selectedWidth / 2))
        drawRoundRect(primary.copy(alpha = 0.12f), selectionTopLeft, selectionSize, selectionCorner)

        listOf(100, 50).forEach { level ->
            val gridY = y(level.toDouble())
            drawLine(grid, Offset(plotLeft, gridY), Offset(plotRight, gridY), 1.dp.toPx())
            drawLabel(textMeasurer.measure("$level%", labelStyle), 0f, gridY)
        }

        chart.gaps.forEach { drawHatch(x(it.startMs), x(it.endMs), areaTop, areaBottom, notRecorded) }

        // The curve is drawn once per color, each time only where it belongs.
        fun drawCurve(color: Color) {
            chart.batteryLines.forEach { line ->
                if (line.size == 1) {
                    drawCircle(color, 2.dp.toPx(), Offset(x(line[0].timeMs), y(line[0].percent)))
                    return@forEach
                }
                val curve = Path()
                line.forEachIndexed { index, point ->
                    val px = x(point.timeMs)
                    val py = y(point.percent)
                    if (index == 0) curve.moveTo(px, py) else curve.lineTo(px, py)
                }
                val area = Path().apply {
                    addPath(curve)
                    lineTo(x(line.last().timeMs), areaBottom)
                    lineTo(x(line.first().timeMs), areaBottom)
                    close()
                }
                drawPath(
                    area,
                    Brush.verticalGradient(
                        listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0.06f)),
                        startY = areaTop,
                        endY = areaBottom
                    )
                )
                drawPath(
                    curve,
                    color,
                    style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
        val chargingRanges = chart.charging.map { x(it.startMs) to x(it.endMs) }.sortedBy { it.first }
        var from = plotLeft - 2.dp.toPx()
        chargingRanges.forEach { (start, end) ->
            if (start > from) clipRect(left = from, right = start) { drawCurve(primary) }
            clipRect(left = maxOf(start, from), right = maxOf(end, from)) { drawCurve(charging) }
            from = maxOf(from, end)
        }
        clipRect(left = from, right = plotRight + 2.dp.toPx()) { drawCurve(primary) }

        // One band: dark while awake, light while asleep, empty when not recorded.
        val band = Path().apply {
            addRoundRect(
                RoundRect(plotLeft, bandTop, plotRight, bandBottom, CornerRadius(BandHeight.toPx() / 2))
            )
        }
        clipPath(band) {
            drawRect(
                colors.surfaceContainerHighest,
                Offset(plotLeft, bandTop),
                Size(plotWidth, bandBottom - bandTop)
            )
            chart.activity.forEach { item ->
                val awake = item.session.state == BehaviorState.AWAKE
                val left = x(item.span.startMs)
                val right =
                    if (awake) maxOf(x(item.span.endMs), left + 1.5.dp.toPx()) else x(item.span.endMs)
                drawRect(
                    if (awake) primary else asleep,
                    Offset(left, bandTop),
                    Size(right - left, bandBottom - bandTop)
                )
            }
        }

        // Blocked false wakes, just above the band.
        chart.protectedWakes.forEach {
            drawCircle(marker, 2.5.dp.toPx(), Offset(x(it), bandTop - BandGap.toPx() / 2))
        }

        // With a controller, the selected period gets an outline too.
        if (exploring) {
            drawRoundRect(
                primary,
                selectionTopLeft,
                selectionSize,
                selectionCorner,
                style = Stroke(2.dp.toPx())
            )
        }

        // Cursor while a finger slides across the chart.
        scrubX?.let { cursor ->
            drawLine(primary, Offset(cursor, areaTop), Offset(cursor, bandBottom), 1.5.dp.toPx())
        }

        val axisY = bandBottom + AxisHeight.toPx() / 2 + 3.dp.toPx()
        val labels = axisLabels.map { textMeasurer.measure(it.label, labelStyle) }
        val centers = axisLabels.map { x(it.labelCenterMs ?: it.timeMs) }
        val stride =
            AxisLabelRules.stride(
                centers = centers,
                widths = labels.map { it.size.width.toFloat() },
                gap = 10.dp.toPx(),
                min = plotLeft,
                max = plotRight
            )
        for (index in labels.indices step stride) {
            val width = labels[index].size.width.toFloat()
            drawLabel(labels[index], AxisLabelRules.start(centers[index], width, plotLeft, plotRight), axisY)
        }
    }
}

@Composable
private fun darkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
private fun chargingColor(): Color = if (darkTheme()) ChargingColorDark else ChargingColor

/** The same blue as "awake", much lighter. */
@Composable
private fun asleepColor(): Color =
    MaterialTheme.colorScheme.primary.copy(alpha = if (darkTheme()) 0.38f else 0.25f)

private fun BehaviorHistoryChart.activityAtX(x: Float, gutter: Float, width: Float): HistoryActivitySpan? {
    val plotWidth = width - gutter
    if (x < gutter || plotWidth <= 0f) return null
    val fraction = (x - gutter) / plotWidth
    return activityAt(fromMs + ((toMs - fromMs) * fraction).toLong())
}

private fun DrawScope.drawHatch(left: Float, right: Float, top: Float, bottom: Float, color: Color) {
    if (right <= left) return
    val step = 6.dp.toPx()
    clipRect(left = left, top = top, right = right, bottom = bottom) {
        var start = left - (bottom - top)
        while (start < right) {
            drawLine(color, Offset(start, bottom), Offset(start + (bottom - top), top), 1.dp.toPx())
            start += step
        }
    }
}

private fun DrawScope.drawLabel(label: TextLayoutResult, left: Float, centerY: Float) {
    drawText(label, topLeft = Offset(left, centerY - label.size.height / 2f))
}

private class AxisTick(val timeMs: Long, val label: String, val labelCenterMs: Long? = null)

private val TickStepsMinutes = listOf(15L, 30L, 60L, 120L, 180L, 360L)

private fun axisTicks(fromMs: Long, toMs: Long, clock: Clock): List<AxisTick> {
    val zone = ZoneId.systemDefault()
    val locale = Locale.getDefault()
    val spanMinutes = (toMs - fromMs) / 60_000L
    return when {
        spanMinutes <= 36 * 60 -> {
            // About four time labels, on round local times.
            val step = TickStepsMinutes.firstOrNull { spanMinutes / it <= 4 } ?: 360L
            val start = Instant.ofEpochMilli(fromMs).atZone(zone).truncatedTo(ChronoUnit.MINUTES)
            val minuteOfDay = start.hour * 60L + start.minute
            val first = start.minusMinutes(minuteOfDay % step)
            generateSequence(first) { it.plusMinutes(step) }
                .map { it.toInstant().toEpochMilli() }
                .dropWhile { it <= fromMs }
                .takeWhile { it < toMs }
                .map { AxisTick(it, clock(it)) }
                .toList()
        }
        else -> {
            val formatter = DateTimeFormatter.ofPattern("EEE d", locale)
            val first = Instant.ofEpochMilli(fromMs).atZone(zone).toLocalDate().plusDays(1)
            generateSequence(first) { it.plusDays(1) }
                .map { it.atStartOfDay(zone) }
                .takeWhile { it.toInstant().toEpochMilli() < toMs }
                .map { midnight ->
                    val time = midnight.toInstant().toEpochMilli()
                    val noon = midnight.plusHours(12).toInstant().toEpochMilli()
                    AxisTick(time, midnight.format(formatter), noon.takeIf { it < toMs })
                }
                .filter { it.labelCenterMs != null }
                .toList()
        }
    }
}

/** Only names the colors that are on the chart. */
@Composable
private fun HistoryLegend(chart: BehaviorHistoryChart) {
    val colors = MaterialTheme.colorScheme
    val states = chart.activity.map { it.session.state }.toSet()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (BehaviorState.AWAKE in states) {
            LegendItem(colors.primary, stringResource(R.string.history_state_awake))
        }
        if (BehaviorState.STANDBY in states) {
            LegendItem(asleepColor(), stringResource(R.string.history_state_asleep))
        }
        if (chart.charging.isNotEmpty()) {
            LegendItem(chargingColor(), stringResource(R.string.stats_charging))
        }
        if (chart.protectedWakes.isNotEmpty()) {
            LegendItem(colors.onSurface.copy(alpha = 0.75f), stringResource(R.string.history_legend_false_wake))
        }
        if (chart.gaps.isNotEmpty()) {
            LegendItem(
                colors.onSurfaceVariant.copy(alpha = 0.55f),
                stringResource(R.string.history_legend_not_recorded),
                hatched = true
            )
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, hatched: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (hatched) {
            // Same diagonal hatching as unrecorded periods on the chart.
            Canvas(Modifier.size(10.dp)) {
                drawHatch(0f, size.width, 0f, size.height, color)
            }
        } else {
            Box(Modifier.size(8.dp).background(color, CircleShape))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HistorySelectionDetails(
    chart: BehaviorHistoryChart,
    selected: HistoryActivitySpan,
    clock: Clock
) {
    val session = selected.session
    val ongoing = session.end == BehaviorSessionEnd.ONGOING
    val stateLabel = stringResource(
        if (session.state == BehaviorState.AWAKE) R.string.history_state_awake else R.string.history_state_asleep
    )
    val now = stringResource(R.string.history_detail_now)
    val period = remember(session.startedAt, session.endedAt, ongoing, now, chart.toMs) {
        formatPeriod(session.startedAt, session.endedAt, if (ongoing) now else null, chart.toMs, clock)
    }

    val whole = HistorySpan(session.startedAt, session.endedAt)
    val startPercent = session.startBattery?.let { it.precisePercent ?: it.percent?.toDouble() }
    // Every change of level is recorded, so the last one is still true now.
    val endBattery =
        session.endBattery ?: session.observations.lastOrNull { it.battery != null }?.battery
    val endPercent = endBattery?.let { it.precisePercent ?: it.percent?.toDouble() }
    // The whole session, like its battery level: the chart itself is clipped to
    // the visible window and would miss charging before it.
    val powerSummary = remember(session) {
        BehaviorHistoryChartBuilder
            .build(listOf(session), session.startedAt, session.endedAt)
            .powerDuring(whole)
    }

    val start = startPercent?.let { percentLabel(it) }
    val end = endPercent?.let { percentLabel(it) }
    val battery =
        when {
            start != null && end != null && start != end ->
                stringResource(R.string.history_detail_battery, start, end)
            else -> start ?: end
        }
    val drain = standbyDrainPerHour(session)?.let {
        stringResource(R.string.stats_percent_per_hour_value, formatPercentTwoDecimals(it))
    }
    val power = stringResource(
        when (powerSummary) {
            BehaviorHistoryChart.PowerSummary.ON_BATTERY -> R.string.history_power_on_battery
            BehaviorHistoryChart.PowerSummary.CHARGING -> R.string.history_power_charging
            BehaviorHistoryChart.PowerSummary.PARTLY_CHARGING -> R.string.history_power_partly_charging
            BehaviorHistoryChart.PowerSummary.PLUGGED_IN_NOT_CHARGING -> R.string.history_power_not_charging
        }
    )
    val lid = when (chart.lidClosedDuring(whole)) {
        BehaviorHistoryChart.Coverage.NONE -> null
        BehaviorHistoryChart.Coverage.PART -> stringResource(R.string.history_lid_partly_closed)
        BehaviorHistoryChart.Coverage.WHOLE -> stringResource(R.string.history_lid_closed)
    }
    val display = when (chart.externalDisplayDuring(whole)) {
        BehaviorHistoryChart.Coverage.NONE -> null
        BehaviorHistoryChart.Coverage.PART -> stringResource(R.string.history_display_partly)
        BehaviorHistoryChart.Coverage.WHOLE -> stringResource(R.string.history_display)
    }
    val falseWakes = when (session.protectedWakeCount) {
        0 -> null
        1 -> stringResource(R.string.history_summary_false_wakes_singular)
        else -> stringResource(R.string.history_summary_false_wakes_plural, session.protectedWakeCount)
    }

    val colors = MaterialTheme.colorScheme
    val heading = stringResource(R.string.history_detail_heading, stateLabel, period)
    val details = listOfNotNull(battery, drain, power, lid, display, falseWakes).joinToString(", ")
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = colors.onSurface, fontWeight = FontWeight.SemiBold)) {
                append(heading)
            }
            append(" · ")
            append(details)
        },
        modifier = Modifier.testTag("history_selection"),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onSurfaceVariant
    )
}

/** "69%" rather than "69.0%"; the decimal only when there is one. */
@Composable
private fun percentLabel(value: Double): String =
    stringResource(R.string.stats_percent_value, formatPercentOneDecimal(value).removeSuffix(".0"))

/**
 * Battery used during an on-battery standby of at least 10 minutes. Power is
 * judged on the whole session, like the endpoints, not on the visible window.
 */
private fun standbyDrainPerHour(session: BehaviorSession): Double? {
    if (session.state != BehaviorState.STANDBY) return null
    if (!session.onBatteryThroughout) return null
    val change = session.batteryChangePercent ?: return null
    val hours = (session.endedAt - session.startedAt) / 3_600_000.0
    if (hours < 10.0 / 60) return null
    return (-change).coerceAtLeast(0.0) / hours
}

/** Within the last 24 hours, the time says it all. Before that, the day is needed. */
private fun formatPeriod(
    startMs: Long,
    endMs: Long,
    ongoingLabel: String?,
    windowEndMs: Long,
    clock: Clock
): String {
    val zone = ZoneId.systemDefault()
    val dayFormat = DateTimeFormatter.ofPattern("EEE d", Locale.getDefault())
    val start: ZonedDateTime = Instant.ofEpochMilli(startMs).atZone(zone)
    val end: ZonedDateTime = Instant.ofEpochMilli(endMs).atZone(zone)
    val withDays = windowEndMs - startMs > HistoryRange.DAY.durationMs
    val startText = if (withDays) "${start.format(dayFormat)}, ${clock(startMs)}" else clock(startMs)
    val endText = ongoingLabel
        ?: if (withDays && start.toLocalDate() != end.toLocalDate()) {
            "${end.format(dayFormat)}, ${clock(endMs)}"
        } else {
            clock(endMs)
        }
    return "$startText – $endText"
}
