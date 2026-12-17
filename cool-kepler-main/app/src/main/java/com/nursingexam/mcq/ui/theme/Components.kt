package com.nursingexam.mcq.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text

/** Standard side padding on every screen. */
val ScreenPadding = 24.dp
private val MinTap = 48.dp

/** Tiny red monospace breadcrumb, e.g. "nursingmcq / home". */
@Composable
fun Breadcrumb(text: String, modifier: Modifier = Modifier) {
    Text(text = text, style = InkText.Breadcrumb, modifier = modifier)
}

/** Huge, heavy, tightly-set headline that shrinks (instead of being cut off) when it doesn't fit. */
@Composable
fun Headline(text: String, modifier: Modifier = Modifier, maxSize: TextUnit = 44.sp) {
    var size by remember(text, maxSize) { mutableFloatStateOf(maxSize.value) }
    Text(
        text = text,
        style = InkText.Headline.copy(fontSize = size.sp, lineHeight = (size * 1.0f).sp),
        maxLines = 4,
        softWrap = true,
        onTextLayout = { r ->
            // Shrink while a single word is wider than the line, or the text runs past 4 lines.
            if ((r.didOverflowWidth || r.didOverflowHeight || r.hasVisualOverflow) && size > 24f) size *= 0.92f
        },
        modifier = modifier
    )
}

/** Small lowercase monospace label above a field or section. */
@Composable
fun MonoLabel(text: String, modifier: Modifier = Modifier, color: Color = Ink.Dim) {
    Text(text = text, style = InkText.Label.copy(color = color), modifier = modifier)
}

@Composable
fun ErrorText(text: String, modifier: Modifier = Modifier) {
    Text(text = text, style = InkText.Error, modifier = modifier)
}

@Composable
fun ThinDivider(modifier: Modifier = Modifier, color: Color = Ink.Line) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

/** Thin red progress line. */
@Composable
fun ProgressLine(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(2.dp).background(Ink.Line)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(2.dp).background(Ink.Accent))
    }
}

/**
 * Standard page: near-black, scrolls, respects status/navigation bars and the keyboard.
 * [bottomBar] stays pinned above the gesture bar and keyboard.
 */
@Composable
fun InkScaffold(
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val sides = WindowInsetsSides.Horizontal
    Scaffold(
        containerColor = Ink.Bg,
        contentColor = Ink.Fg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        // Bars carry the system-bar insets themselves; the bottom one also lifts above the keyboard.
        topBar = {
            Column(Modifier.windowInsetsPadding(WindowInsets.systemBars.only(sides + WindowInsetsSides.Top))) { topBar() }
        },
        bottomBar = {
            Column(
                Modifier
                    .imePadding()
                    .windowInsetsPadding(WindowInsets.systemBars.only(sides + WindowInsetsSides.Bottom))
            ) { bottomBar() }
        },
        modifier = modifier
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .let { if (scrollable) it.verticalScroll(rememberScrollState()) else it }
                .padding(horizontal = ScreenPadding),
            content = content
        )
    }
}

/** Breadcrumb + headline block used at the top of every page. */
@Composable
fun PageHeader(breadcrumb: String, headline: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(top = 20.dp, bottom = 24.dp)) {
        Breadcrumb(breadcrumb)
        Spacer(Modifier.height(12.dp))
        Headline(headline)
    }
}

/** Underlined input: no box, no fill; the line turns red on focus. Errors show in red monospace below. */
@Composable
fun InkField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
    secret: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    hint: String? = null
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    var revealed by remember { mutableStateOf(false) }
    val lineColor = if (error != null || focused) Ink.Accent else Ink.Line
    Column(modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        MonoLabel(label)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                textStyle = InkText.Body.copy(fontSize = 18.sp),
                cursorBrush = SolidColor(Ink.Accent),
                keyboardOptions = keyboardOptions,
                visualTransformation = if (secret && !revealed) PasswordVisualTransformation() else VisualTransformation.None,
                interactionSource = source,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp)
            )
            if (secret) {
                Text(
                    text = if (revealed) "hide" else "show",
                    style = InkText.Label.copy(color = Ink.Fg),
                    modifier = Modifier
                        .heightIn(min = MinTap)
                        .clickable(role = Role.Button) { revealed = !revealed }
                        .padding(start = 12.dp)
                        .wrapCenter()
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(if (focused || error != null) 2.dp else 1.dp).background(lineColor))
        if (hint != null && error == null) MonoLabel(hint, Modifier.padding(top = 6.dp))
        if (error != null) ErrorText(error, Modifier.padding(top = 6.dp))
    }
}

private fun Modifier.wrapCenter(): Modifier = this

/** Full-width main button: solid red (or white), sharp corners, bold lowercase text, slight press animation. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    white: Boolean = false
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, label = "press")
    val bg = when {
        !enabled -> Ink.Line
        white -> Ink.Fg
        else -> Ink.Accent
    }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .scale(scale)
            .background(bg, RectangleShape)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = InkText.Button.copy(color = if (enabled) Ink.OnAccent else Ink.Dim),
            maxLines = 2
        )
    }
}

/** Plain outline button. */
@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, label = "press")
    val color = when {
        !enabled -> Ink.Dim
        danger -> Ink.Accent
        else -> Ink.Fg
    }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .scale(scale)
            .border(1.dp, if (danger && enabled) Ink.Accent else Ink.Line, RectangleShape)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text = text, style = InkText.Button.copy(color = color, fontWeight = FontWeight.Bold), maxLines = 2)
    }
}

/** Small underlined text link. */
@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Ink.Fg) {
    Box(
        modifier
            .heightIn(min = MinTap)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = InkText.Mono.copy(
                color = if (enabled) color else Ink.Dim,
                textDecoration = TextDecoration.Underline
            )
        )
    }
}

/**
 * Plain list row: big bold title, small grey monospace detail, a small "→" (or a custom trailing text).
 * No card, just a thin line underneath.
 */
@Composable
fun InkRow(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    trailing: String? = "→",
    titleColor: Color = Ink.Fg,
    onClick: (() -> Unit)? = null
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Column(
        modifier
            .fillMaxWidth()
            .background(if (pressed) Ink.Selected else Color.Transparent)
            .let {
                if (onClick != null) it.clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick) else it
            }
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(text = title, style = InkText.RowTitle.copy(color = titleColor))
                if (!detail.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(text = detail, style = InkText.MonoDim, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                Text(text = trailing, style = InkText.Mono.copy(color = Ink.Dim))
            }
        }
        ThinDivider()
    }
}

/** Section label with a thin line, e.g. "01  your people". */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(top = 28.dp)) {
        MonoLabel(text, Modifier.padding(bottom = 10.dp))
        ThinDivider()
    }
}

/** A dialog in the same style: near-black, sharp, plain buttons. */
@Composable
fun InkDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissText: String = "close",
    confirmEnabled: Boolean = true,
    danger: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ink.Raised,
        shape = RectangleShape,
        tonalElevation = 0.dp,
        title = { Text(title, style = InkText.RowTitle.copy(fontSize = 24.sp, lineHeight = 26.sp)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        },
        confirmButton = {
            if (confirmText != null && onConfirm != null) {
                TextLink(confirmText, onConfirm, enabled = confirmEnabled, color = if (danger) Ink.Accent else Ink.Fg)
            }
        },
        dismissButton = { TextLink(dismissText, onDismiss, color = Ink.Dim) }
    )
}

@Composable
fun BodyText(text: String, modifier: Modifier = Modifier, color: Color = Ink.Fg) {
    Text(text = text, style = InkText.Body.copy(color = color), modifier = modifier)
}

@Composable
fun SmallText(text: String, modifier: Modifier = Modifier, color: Color = Ink.Dim) {
    Text(text = text, style = InkText.MonoDim.copy(color = color), modifier = modifier)
}

/** Draws a thin line along the bottom of this element. */
fun Modifier.bottomLine(color: Color = Ink.Line, width: Float = 1f): Modifier = drawBehind {
    drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = width)
}

fun Modifier.describe(text: String): Modifier = semantics { contentDescription = text }

val RowInsets = PaddingValues(vertical = 14.dp)

/** Small line icon (a circle, half filled) that switches between light and dark. 48dp tap area. */
@Composable
fun ThemeToggle(modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val dark = ThemeMode.dark
    val fg = Ink.Fg
    Box(
        modifier
            .size(MinTap)
            .semantics { contentDescription = if (dark) "Switch to light mode" else "Switch to dark mode" }
            .clickable(role = Role.Button) { ThemeMode.toggle(context) },
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
            val r = size.minDimension / 2f - 1.dp.toPx()
            drawCircle(fg, radius = r, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()))
            // filled right half
            drawArc(
                fg, startAngle = -90f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(center.x - r, center.y - r),
                size = androidx.compose.ui.geometry.Size(r * 2, r * 2)
            )
        }
    }
}
/** Small outlined tag, e.g. "timed", "previous year", "locked". */
@Composable
fun OutlineTag(text: String, modifier: Modifier = Modifier, color: Color = Ink.Dim) {
    Text(
        text = text,
        style = InkText.Label.copy(color = color, fontSize = 11.sp, lineHeight = 14.sp),
        maxLines = 1,
        modifier = modifier
            .border(1.dp, color, RectangleShape)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/**
 * One option of a pick-one choice (e.g. timed / practice): a big bordered block.
 * Selected = red border, lighter background and the words "✓ selected" (never colour alone).
 */
@Composable
fun ChoiceBlock(
    title: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .background(if (selected) Ink.Selected else Color.Transparent, RectangleShape)
            .border(if (selected) 2.dp else 1.dp, if (selected) Ink.Accent else Ink.Line, RectangleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Text(
                text = title,
                style = InkText.RowTitle.copy(color = if (selected) Ink.Fg else Ink.Dim),
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Text(
                    text = "✓ selected",
                    style = InkText.Label.copy(color = Ink.Accent, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(text = detail, style = InkText.MonoDim)
    }
}

/** Groups choice blocks so only one reads as selected to screen readers, with even spacing. */
@Composable
fun ChoiceGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

/**
 * A row in a list of tests (or history): small number on the left, bold title, grey monospace details,
 * a status ("new" in grey, "done 72%" in the main text colour), outlined tags, thin line underneath.
 * Pressed rows get a slightly lighter background. At least 72dp tall.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestRow(
    title: String,
    modifier: Modifier = Modifier,
    number: String? = null,
    detail: String? = null,
    extra: String? = null,
    status: String? = null,
    statusDone: Boolean = false,
    tags: List<String> = emptyList(),
    trailing: String? = null,
    onClick: (() -> Unit)? = null
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    // On narrow screens or big text, tags go under the details instead of squeezing the title.
    val tagsBelow = config.screenWidthDp < 360 || fontScale > 1.3f

    Column(
        modifier
            .fillMaxWidth()
            .background(if (pressed) Ink.Selected else Color.Transparent)
            .let {
                if (onClick != null) it.clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick) else it
            }
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(vertical = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (number != null) {
                Text(
                    text = number,
                    style = InkText.Label.copy(color = Ink.Dim, fontSize = 13.sp),
                    modifier = Modifier.width(38.dp).padding(top = 4.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(text = title, style = InkText.RowTitle)
                if (!detail.isNullOrBlank() || status != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            if (!detail.isNullOrBlank()) append(detail)
                            if (status != null) {
                                if (!detail.isNullOrBlank()) append(" · ")
                                pushStyle(
                                    androidx.compose.ui.text.SpanStyle(
                                        color = if (statusDone) Ink.Fg else Ink.Dim,
                                        fontWeight = if (statusDone) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                                append(status)
                                pop()
                            }
                        },
                        style = InkText.MonoDim
                    )
                }
                if (!extra.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(text = extra, style = InkText.MonoDim, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                if (tagsBelow && tags.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tags.forEach { OutlineTag(it) }
                    }
                }
            }
            if (!tagsBelow && tags.isNotEmpty()) {
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tags.forEach { OutlineTag(it) }
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(10.dp))
                Text(text = trailing, style = InkText.Mono.copy(color = Ink.Dim), modifier = Modifier.padding(top = 2.dp))
            }
        }
        ThinDivider()
    }
}