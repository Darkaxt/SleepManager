package com.med.sleepmanager.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.med.sleepmanager.R
import com.med.sleepmanager.rules.DeviceNames
import com.med.sleepmanager.ui.components.CardShape
import com.med.sleepmanager.ui.components.ControllerHints
import com.med.sleepmanager.ui.components.HideStatusBar
import com.med.sleepmanager.ui.components.MainButton
import com.med.sleepmanager.ui.components.QuietButton
import com.med.sleepmanager.ui.controller.LocalController
import com.med.sleepmanager.ui.controller.controllerScroll
import kotlinx.coroutines.android.awaitFrame

internal val deviceName: String
    get() = DeviceNames.friendly("${Build.MANUFACTURER} ${Build.BRAND}", Build.MODEL)

@Composable
internal fun SetupScreen(
    options: List<RecommendedOption>,
    onUseRecommended: () -> Unit,
    onChooseMyself: () -> Unit,
    device: String = deviceName
) {
    HideStatusBar()
    BoxWithConstraints(Modifier.fillMaxSize().testTag("setup_screen")) {
        val sideBySide = maxWidth >= 640.dp
        val fontScale = LocalDensity.current.fontScale
        val insets = WindowInsets.safeDrawing.asPaddingValues()
        // Sized without the status bar, which is about to hide: the page keeps its layout.
        val top = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
        val height = maxHeight - top - insets.calculateBottomPadding()
        val free = maxHeight - insets.calculateTopPadding() - insets.calculateBottomPadding()
        // On a low screen, the blue panel only has room for the essentials.
        val low = height < 480.dp
        val welcomeWidth = maxWidth * 0.43f
        val wrapped = if (maxWidth < 720.dp) 48.dp else 0.dp
        if (sideBySide) {
            Row(Modifier.fillMaxSize()) {
                WelcomePanel(
                    modifier = Modifier
                        .width(welcomeWidth)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    content = Modifier
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Start + WindowInsetsSides.Vertical
                            )
                        )
                        .heightIn(min = free)
                        .padding(
                            horizontal = if (low) 24.dp else 32.dp,
                            vertical = if (low) 20.dp else 28.dp
                        ),
                    room = DpSize(
                        welcomeWidth - insets.calculateStartPadding(LocalLayoutDirection.current) -
                            (if (low) 48.dp else 64.dp),
                        height - (if (low) 40.dp else 56.dp)
                    )
                )
                val scroll = rememberScrollState()
                // On a tall screen, larger text rather than an empty space above the buttons.
                val roomy = height >= (300.dp + wrapped + 64.dp * options.size) * fontScale
                val tight = height < (246.dp + wrapped + 51.dp * options.size) * fontScale
                // A very low screen only names the options. On a narrow one, some texts take two lines.
                val texts = (148.dp + wrapped + 48.dp * options.size) * fontScale
                val close = height < 90.dp + texts
                val titlesOnly = height < 74.dp + texts
                val gap = if (roomy) 18.dp else if (close) 6.dp else if (tight) 8.dp else 12.dp
                val edge = if (close) 6.dp else if (tight) 10.dp else if (low) 14.dp else 20.dp
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .controllerScroll(scroll)
                        .verticalScroll(scroll)
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.End + WindowInsetsSides.Vertical
                            )
                        )
                        .heightIn(min = free)
                        .padding(horizontal = 28.dp, vertical = edge),
                    verticalArrangement = CenteredAboveLast
                ) {
                    Column(
                        modifier = Modifier.padding(bottom = gap),
                        verticalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        Recommended(
                            options,
                            device,
                            spacing = gap,
                            title =
                                if (roomy) {
                                    MaterialTheme.typography.titleLarge.copy(fontSize = 25.sp, lineHeight = 32.sp)
                                } else if (titlesOnly) {
                                    MaterialTheme.typography.titleMedium
                                } else {
                                    MaterialTheme.typography.titleLarge
                                },
                            large = roomy,
                            titlesOnly = titlesOnly
                        )
                        SaveHint()
                    }
                    Choices(onUseRecommended, onChooseMyself)
                }
            }
        } else {
            val scroll = rememberScrollState()
            val screen = maxHeight
            // Small square screens: closer together, so that both buttons show at once.
            val tight = height < (440.dp + 56.dp * options.size) * fontScale
            // Leaves room for the button hints, which come with the first press.
            val smallTitles = height < (364.dp + 48.dp * options.size) * fontScale
            val narrow = maxWidth < 380.dp * fontScale
            // On a very low screen, both buttons share a line, then the options lose their descriptions.
            val oneRow =
                height < 130.dp + (200.dp + 46.dp * options.size) * fontScale &&
                    maxWidth >= 145.dp + 262.dp * fontScale
            val titlesOnly =
                height < (if (oneRow) 100.dp + (152.dp + 46.dp * options.size) * fontScale
                else 130.dp + (200.dp + 46.dp * options.size) * fontScale)
            // The lowest screens put two options on a line.
            val paired = titlesOnly && height < 100.dp + (128.dp + 26.dp * options.size) * fontScale
            val tiny = (smallTitles && narrow) || oneRow || titlesOnly
            // Closer together rather than without the name.
            val close = tiny || height < (350.dp + 56.dp * options.size) * fontScale
            val margin = if (titlesOnly) 4.dp else if (close) 6.dp else if (tight) 12.dp else 20.dp
            // The options and buttons take what they need at the bottom, where the thumbs
            // are, and the welcome gets the rest: a card on a console, or a panel and
            // larger text on a tall screen.
            val tall = height >= (480.dp + 64.dp * options.size) * fontScale
            val panel = screen * 0.42f
            val panelMargin = 24.dp
            val smallest =
                when {
                    tall -> 28
                    narrow -> 18
                    else -> 21
                }
            val roomWidth = maxWidth - 48.dp
            // The text keeps its size when the button hints come up.
            val hints = if (LocalController.current.active) 0.dp else ButtonHintsHeight
            SubcomposeLayout(
                modifier = Modifier
                    .controllerScroll(scroll)
                    .verticalScroll(scroll)
            ) { constraints ->
                val below = subcompose("choices") {
                    Column(
                        modifier = Modifier
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                                )
                            )
                            .padding(horizontal = 24.dp, vertical = margin),
                        verticalArrangement = CenteredAboveLast
                    ) {
                        val gap = if (titlesOnly) 4.dp else if (close) 6.dp else if (tight) 8.dp else if (tall) 20.dp else 16.dp
                        Column(
                            modifier = Modifier.padding(bottom = gap),
                            verticalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            Recommended(
                                options,
                                device,
                                spacing = if (titlesOnly) 4.dp else if (close) 6.dp else if (tight) 8.dp else if (tall) 18.dp else 12.dp,
                                title =
                                    if (tiny) {
                                        MaterialTheme.typography.titleMedium
                                    } else {
                                        MaterialTheme.typography.titleLarge
                                    },
                                large = tall,
                                titlesOnly = titlesOnly,
                                paired = paired
                            )
                            SaveHint()
                        }
                        Choices(onUseRecommended, onChooseMyself, oneRow)
                    }
                }.first()
                val needed = below.maxIntrinsicHeight(constraints.maxWidth)
                val left = screen.toPx() - needed
                val above =
                    subcompose("welcome") {
                        val safe =
                            Modifier.windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Top
                                )
                            )
                        if (tall) {
                            WelcomePanel(
                                modifier = Modifier.fillMaxWidth(),
                                content = safe
                                    .heightIn(min = panel - top)
                                    .padding(horizontal = 24.dp, vertical = panelMargin),
                                room = DpSize(roomWidth, panel - top - panelMargin * 2),
                                smallest = smallest
                            )
                        } else {
                            WelcomeCard(
                                modifier = safe.fillMaxWidth().padding(start = 24.dp, top = margin, end = 24.dp),
                                room = DpSize(roomWidth, left.toDp() - top - margin - hints),
                                smallest = smallest,
                                short = titlesOnly
                            )
                        }
                    }.first().measure(constraints.copy(minHeight = 0))
                val rest =
                    below.measure(
                        constraints.copy(minHeight = (screen.roundToPx() - above.height).coerceAtLeast(0))
                    )
                layout(constraints.maxWidth, above.height + rest.height) {
                    above.place(0, 0)
                    rest.place(0, above.height)
                }
            }
        }
    }
}

@Composable
private fun SaveHint() {
    Text(
        stringResource(R.string.setup_save_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** The last child stays at the bottom, the one above is centered in what is left. */
private val CenteredAboveLast = object : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        var y = (totalSize - sizes.sum()).coerceAtLeast(0) / 2
        sizes.forEachIndexed { index, size ->
            if (index == sizes.lastIndex) y = maxOf(y, totalSize - size)
            outPositions[index] = y
            y += size
        }
    }
}

/** The name, then the two sentences, on a blue panel. */
@Composable
private fun WelcomePanel(modifier: Modifier, content: Modifier, room: DpSize, smallest: Int = 24) {
    val colors = MaterialTheme.colorScheme
    val headline = rememberHeadline(room, smallest, spacing = 12.dp, nameSpacing = 24.dp)
    Box(
        modifier = Modifier.background(colors.primary).then(modifier),
        propagateMinConstraints = true
    ) {
        Column(
            modifier = content,
            verticalArrangement =
                Arrangement.spacedBy(24.dp, if (headline.named) Alignment.Top else Alignment.CenterVertically)
        ) {
            if (headline.named) AppName(colors.onPrimary)
            Sentences(headline, spacing = 12.dp)
        }
    }
}

/** The name on the page, then the two sentences, or only the first if [short], in a card like the one at the top of Stats. */
@Composable
private fun WelcomeCard(modifier: Modifier, room: DpSize, smallest: Int, short: Boolean) {
    val colors = MaterialTheme.colorScheme
    val side = if (room.width < 340.dp) 14.dp else 20.dp
    val edge = if (short) 8.dp else if (room.width < 340.dp) 10.dp else 14.dp
    val headline =
        rememberHeadline(
            DpSize(room.width - side * 2, room.height - edge * 2),
            smallest,
            spacing = 6.dp,
            nameSpacing = 10.dp,
            short = short
        )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (headline.named) AppName(colors.primary)
        Box(
            Modifier
                .fillMaxWidth()
                .background(colors.primary, CardShape)
                .padding(horizontal = side, vertical = edge)
        ) {
            Sentences(headline, spacing = 6.dp, short = short)
        }
    }
}

@Composable
private fun AppName(color: Color) {
    Row(
        modifier = Modifier.testTag("setup_name"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(painterResource(R.drawable.ic_logo), null, Modifier.size(LogoSize), tint = color)
        Text(stringResource(R.string.app_name), style = nameStyle, color = color)
    }
}

@Composable
private fun Sentences(headline: Headline, spacing: Dp, short: Boolean = false) {
    val color = MaterialTheme.colorScheme.onPrimary
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        Text(headline.text, style = headlineStyle(LocalTextStyle.current, headline.size), color = color)
        if (!short) {
            Text(
                stringResource(R.string.setup_description),
                style = descriptionStyle(MaterialTheme.typography.bodyLarge, headline.size),
                color = color
            )
        }
    }
}

private class Headline(val text: String, val size: Int, val named: Boolean)

/**
 * The headline as large as [room] allows, on one line or with one sentence per line, and
 * whether the name of the app fits above it.
 */
@Composable
private fun rememberHeadline(
    room: DpSize,
    smallest: Int,
    spacing: Dp,
    nameSpacing: Dp,
    short: Boolean = false
): Headline {
    val oneLine = stringResource(R.string.setup_headline)
    val twoLines = remember(oneLine) { oneLine.replace(Regex("(?<=\\.) "), "\n") }
    val description = stringResource(R.string.setup_description)
    val name = stringResource(R.string.app_name)
    val nameStyle = nameStyle
    val base = LocalTextStyle.current
    val body = MaterialTheme.typography.bodyLarge
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(room, smallest, spacing, nameSpacing, short, oneLine, description, base, body, density) {
        with(density) {
            val width = room.width.roundToPx().coerceAtLeast(0)
            fun largest(text: String, from: Int, height: Int): Int? =
                (LARGEST_HEADLINE downTo from).firstOrNull { size ->
                    val title = measurer.measure(text, headlineStyle(base, size), softWrap = false).size
                    val below =
                        if (short) {
                            0
                        } else {
                            spacing.roundToPx() +
                                measurer.measure(
                                    description,
                                    descriptionStyle(body, size),
                                    constraints = Constraints(maxWidth = width)
                                ).size.height
                        }
                    title.width <= width && title.height + below <= height
                }
            fun fit(height: Int, named: Boolean): Headline? {
                val one = largest(oneLine, minOf(smallest, SMALLEST_ON_ONE_LINE), height)
                val two = if (short) null else largest(twoLines, smallest, height)
                return when {
                    // One line is preferred, even slightly smaller.
                    one != null && one + 4 >= (two ?: 0) -> Headline(oneLine, one, named)
                    two != null -> Headline(twoLines, two, named)
                    else -> null
                }
            }
            val height = room.height.roundToPx()
            val nameHeight = maxOf(measurer.measure(name, nameStyle).size.height, LogoSize.roundToPx())
            // The name only goes away on a screen too small for both.
            fit(height - nameHeight - nameSpacing.roundToPx(), named = true)
                ?: fit(height, named = false)
                ?: Headline(oneLine, smallest, named = false)
        }
    }
}

private val nameStyle: TextStyle
    @Composable get() = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)

private val LogoSize = 22.dp
private val ButtonHintsHeight = 36.dp
private const val SMALLEST_ON_ONE_LINE = 26
private const val LARGEST_HEADLINE = 56

// On two lines, breaks between the two sentences.
private fun headlineStyle(base: TextStyle, size: Int) =
    base.copy(
        fontSize = size.sp,
        lineHeight = (size * 1.16f).sp,
        letterSpacing = (-0.5).sp,
        fontWeight = FontWeight.Bold,
        lineBreak = LineBreak.Heading
    )

private fun descriptionStyle(base: TextStyle, headline: Int): TextStyle {
    val size = (headline * 0.6f).coerceIn(if (headline < 21) 14f else base.fontSize.value, 28f)
    return base.copy(fontSize = size.sp, lineHeight = (size * 1.35f).sp, lineBreak = LineBreak.Heading)
}

@Composable
private fun Recommended(
    options: List<RecommendedOption>,
    device: String,
    spacing: Dp = 12.dp,
    title: TextStyle = MaterialTheme.typography.titleLarge,
    large: Boolean = false,
    titlesOnly: Boolean = false,
    paired: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        Text(
            stringResource(R.string.setup_recommended_for, device),
            style = title,
            fontWeight = FontWeight.SemiBold
        )
        if (paired) {
            options.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    pair.forEach { RecommendedRow(it, large, titlesOnly) }
                }
            }
        } else {
            options.forEach { RecommendedRow(it, large, titlesOnly) }
        }
    }
}

@Composable
private fun RecommendedRow(option: RecommendedOption, large: Boolean, titlesOnly: Boolean) {
    val typography = MaterialTheme.typography
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(
            painterResource(R.drawable.ic_check),
            contentDescription = null,
            modifier = Modifier.size(if (titlesOnly) 20.dp else 22.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Column {
            Text(
                stringResource(option.title),
                style = if (large) typography.titleMedium else typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            if (!titlesOnly) {
                Text(
                    stringResource(option.description),
                    style = if (large) typography.bodyMedium else typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun Choices(onUseRecommended: () -> Unit, onChooseMyself: () -> Unit, oneRow: Boolean = false) {
    // With a controller, A works from the first screen on.
    val controller = LocalController.current
    val inputMode = LocalInputModeManager.current
    val recommended = remember { FocusRequester() }
    LaunchedEffect(controller.active, oneRow) {
        if (controller.active) {
            awaitFrame()
            inputMode.requestInputMode(InputMode.Keyboard)
            runCatching { recommended.requestFocus() }
        }
    }
    val main = @Composable { modifier: Modifier ->
        MainButton(
            stringResource(R.string.setup_use_recommended),
            onUseRecommended,
            modifier.focusRequester(recommended).testTag("use_recommended")
        )
    }
    val quiet = @Composable {
        QuietButton(
            stringResource(R.string.setup_choose_myself),
            onChooseMyself,
            Modifier.testTag("choose_myself")
        )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (oneRow) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                main(Modifier.weight(1f))
                quiet()
            }
        } else {
            main(Modifier.fillMaxWidth())
            quiet()
        }
        ControllerHints(showPages = false)
    }
}
