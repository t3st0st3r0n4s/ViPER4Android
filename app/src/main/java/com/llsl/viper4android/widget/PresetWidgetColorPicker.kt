package com.llsl.viper4android.widget

import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.llsl.viper4android.ui.components.mouseDragVerticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun WidgetColorMatrix(
    inactiveBackground: Int,
    activeBackground: Int,
    inactiveText: Int,
    activeText: Int,
    inactiveBorder: Int,
    activeBorder: Int,
    onPick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(0.9f))
            Text(stringResource(R.string.preset_widget_inactive), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Text(stringResource(R.string.preset_widget_active), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        WidgetColorRow(stringResource(R.string.preset_widget_background), inactiveBackground, activeBackground, "Widget", "Active", onPick)
        WidgetColorRow(stringResource(R.string.preset_widget_text), inactiveText, activeText, "Text", "Active text", onPick)
        WidgetColorRow(stringResource(R.string.preset_widget_border), inactiveBorder, activeBorder, "Border", "Active border", onPick)
    }
}

@Composable
private fun WidgetColorRow(
    label: String,
    inactive: Int,
    active: Int,
    inactiveKey: String,
    activeKey: String,
    onPick: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.bodyMedium)
        WidgetColorCell(inactive, stringResource(R.string.preset_widget_label_inactive, label), Modifier.weight(1f)) { onPick(inactiveKey) }
        WidgetColorCell(active, stringResource(R.string.preset_widget_label_active, label), Modifier.weight(1f)) { onPick(activeKey) }
    }
}

@Composable
private fun WidgetColorCell(color: Int, label: String, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    val description = stringResource(R.string.preset_widget_label_colour, label)
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        contentAlignment = Alignment.Center,
    ) {
        CheckerboardSwatch(color, Modifier.fillMaxWidth().padding(horizontal = 9.dp).height(26.dp))
    }
}

private fun colorHex(color: Int): String = String.format(Locale.US, "#%08X", color)

private fun parseHex(value: String): Int? {
    val digits = value.trim().removePrefix("#")
    if (!digits.matches(Regex("[0-9a-fA-F]{6}([0-9a-fA-F]{2})?"))) return null
    return try { AndroidColor.parseColor("#$digits") } catch (_: IllegalArgumentException) { null }
}

@Composable
private fun CheckerboardSwatch(color: Int, modifier: Modifier = Modifier, radiusDp: Int = 8) {
    Box(modifier.clip(RoundedCornerShape(radiusDp.dp))) {
        Canvas(Modifier.matchParentSize()) {
            val step = 10.dp.toPx()
            repeat(ceil(size.height / step).toInt()) { y ->
                repeat(ceil(size.width / step).toInt()) { x ->
                    drawRect(
                        if ((x + y) % 2 == 0) Color.White else Color(0xFFC4C4C4),
                        topLeft = Offset(x * step, y * step),
                        size = Size(step, step),
                    )
                }
            }
        }
        Box(Modifier.matchParentSize().background(Color(color)))
    }
}

@Composable
fun WidgetPickerLivePreview(
    presetLabels: List<String>,
    orientation: String,
    gapDp: Int,
    outerInsetDp: Int,
    cornerRadiusDp: Int,
    borderWidthDp: Int,
    textSizeSp: Int,
    textWeight: String,
    identity: String,
    showViperIcon: Boolean,
    inactiveBorder: Int,
    activeBorder: Int,
    inactiveText: Int,
    activeText: Int,
    inactiveBackground: Int,
    activeBackground: Int,
) {
    if (presetLabels.isEmpty()) {
        Text(stringResource(R.string.preset_widget_select_one_preview))
        return
    }

    // Auto uses a horizontal layout in the colour-picker preview.
    val vertical = orientation == "vertical"
    if (vertical) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(outerInsetDp.dp),
            verticalArrangement = Arrangement.spacedBy(gapDp.dp),
        ) {
            presetLabels.forEachIndexed { index, name ->
                WidgetPickerPreviewButton(
                    name = name,
                    active = index == 0,
                    identity = identity,
                    showViperIcon = showViperIcon,
                    textSizeSp = textSizeSp,
                    textWeight = textWeight,
                    inactiveBorder = inactiveBorder,
                    activeBorder = activeBorder,
                    cornerRadiusDp = cornerRadiusDp,
                    borderWidthDp = borderWidthDp,
                    inactiveText = inactiveText,
                    activeText = activeText,
                    inactiveBackground = inactiveBackground,
                    activeBackground = activeBackground,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(outerInsetDp.dp),
            horizontalArrangement = Arrangement.spacedBy(gapDp.dp),
        ) {
            presetLabels.forEachIndexed { index, name ->
                WidgetPickerPreviewButton(
                    name = name,
                    active = index == 0,
                    identity = identity,
                    showViperIcon = showViperIcon,
                    textSizeSp = textSizeSp,
                    textWeight = textWeight,
                    inactiveBorder = inactiveBorder,
                    activeBorder = activeBorder,
                    cornerRadiusDp = cornerRadiusDp,
                    borderWidthDp = borderWidthDp,
                    inactiveText = inactiveText,
                    activeText = activeText,
                    inactiveBackground = inactiveBackground,
                    activeBackground = activeBackground,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun WidgetPickerPreviewButton(
    name: String,
    active: Boolean,
    identity: String,
    showViperIcon: Boolean,
    textSizeSp: Int,
    textWeight: String,
    inactiveBorder: Int,
    activeBorder: Int,
    cornerRadiusDp: Int,
    borderWidthDp: Int,
    inactiveText: Int,
    activeText: Int,
    inactiveBackground: Int,
    activeBackground: Int,
    modifier: Modifier,
) {
    val foreground = if (active) activeText else inactiveText
    val background = if (active) activeBackground else inactiveBackground
    val minHeight = previewTileMinHeight(
        name, textSizeSp, textWeight, identity, showViperIcon, cornerRadiusDp, borderWidthDp,
    )
    Box(
        modifier.heightIn(min = minHeight).border(
            borderWidthDp.dp,
            Color(if (active) activeBorder else inactiveBorder),
            RoundedCornerShape(cornerRadiusDp.dp),
        ),
    ) {
        CheckerboardSwatch(
            background,
            Modifier.matchParentSize().padding(borderWidthDp.dp),
            (cornerRadiusDp - borderWidthDp).coerceAtLeast(0),
        )
        Text(
            name,
            modifier = Modifier.align(Alignment.Center).padding(vertical = 4.dp, horizontal = 4.dp),
            fontSize = textSizeSp.sp,
            lineHeight = (textSizeSp * 1.25f).sp,
            fontWeight = if (textWeight == "bold") FontWeight.Bold else FontWeight.Normal,
            color = Color(foreground),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (identity.isNotBlank()) {
            Row(
                modifier = Modifier.align(Alignment.TopStart).padding(
                     start = identityStartInsetDp(cornerRadiusDp, borderWidthDp).dp,
                     top = identityTopInsetDp(cornerRadiusDp, borderWidthDp).dp,
                     end = identityStartInsetDp(cornerRadiusDp, borderWidthDp).dp,
                 ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (showViperIcon) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(10.dp),
                        tint = Color(foreground),
                    )
                }
                Text(
                    identity,
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    color = Color(foreground),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun PresetWidgetColorPicker(
    title: String,
    initialColor: Int,
    onPreview: (Int) -> Unit,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
    preview: @Composable (Int) -> Unit,
) {
    val originalHsv = remember(initialColor) { FloatArray(3).also { AndroidColor.colorToHSV(initialColor, it) } }
    var hue by remember(initialColor) { mutableFloatStateOf(originalHsv[0]) }
    var saturation by remember(initialColor) { mutableFloatStateOf(originalHsv[1]) }
    var value by remember(initialColor) { mutableFloatStateOf(originalHsv[2]) }
    var alpha by remember(initialColor) { mutableIntStateOf(AndroidColor.alpha(initialColor)) }
    var selected by remember(initialColor) { mutableIntStateOf(initialColor) }
    var hex by remember(initialColor) { mutableStateOf(colorHex(initialColor)) }
    var squareSize by remember { mutableStateOf(IntSize.Zero) }
    var hueWidth by remember { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current

    fun setFromHsv() {
        selected = AndroidColor.HSVToColor(alpha, floatArrayOf(hue, saturation, value))
        hex = colorHex(selected)
        onPreview(selected)
    }

    fun setFromHex(input: String) {
        hex = input.take(9)
        parseHex(hex)?.let { colour ->
            selected = colour
            val hsv = FloatArray(3)
            AndroidColor.colorToHSV(colour, hsv)
            hue = hsv[0]; saturation = hsv[1]; value = hsv[2]
            alpha = AndroidColor.alpha(colour)
            onPreview(colour)
        }
    }

    val touchSquare by rememberUpdatedState(newValue = { point: Offset ->
        if (squareSize.width > 0 && squareSize.height > 0) {
            saturation = (point.x / squareSize.width).coerceIn(0f, 1f)
            value = (1f - point.y / squareSize.height).coerceIn(0f, 1f)
            setFromHsv()
        }
    })
    val touchHue by rememberUpdatedState(newValue = { point: Offset ->
        if (hueWidth > 0) {
            hue = (point.x / hueWidth).coerceIn(0f, 0.99999f) * 360f
            setFromHsv()
        }
    })

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.preset_widget_label_colour, title)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 470.dp).mouseDragVerticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(stringResource(R.string.preset_widget_live_widget_preview), style = MaterialTheme.typography.labelMedium)
                preview(selected)
                Text(stringResource(R.string.preset_widget_saturation_brightness), style = MaterialTheme.typography.labelMedium)
                Canvas(
                    modifier = Modifier.fillMaxWidth().height(156.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .onSizeChanged { squareSize = it }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                touchSquare(down.position)
                                down.consume()
                                do {
                                    val event = awaitPointerEvent()
                                    event.changes.firstOrNull { it.id == down.id && it.pressed }?.let {
                                        touchSquare(it.position)
                                        it.consume()
                                    }
                                } while (event.changes.any { it.id == down.id && it.pressed })
                            }
                        },
                ) {
                    val hueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                    drawRect(brush = Brush.horizontalGradient(listOf(Color.White, hueColor)))
                    drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val dot = Offset(saturation * size.width, (1f - value) * size.height)
                    drawCircle(Color.Black, radius = 9.dp.toPx(), center = dot, style = Stroke(3.dp.toPx()))
                    drawCircle(Color.White, radius = 8.dp.toPx(), center = dot, style = Stroke(2.dp.toPx()))
                }
                Text(stringResource(R.string.preset_widget_hue, hue.roundToInt()), style = MaterialTheme.typography.labelMedium)
                Canvas(
                    modifier = Modifier.fillMaxWidth().height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .onSizeChanged { hueWidth = it.width }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                touchHue(down.position)
                                down.consume()
                                do {
                                    val event = awaitPointerEvent()
                                    event.changes.firstOrNull { it.id == down.id && it.pressed }?.let {
                                        touchHue(it.position)
                                        it.consume()
                                    }
                                } while (event.changes.any { it.id == down.id && it.pressed })
                            }
                        },
                ) {
                    drawRect(brush = Brush.horizontalGradient(
                        listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
                    ))
                    val x = hue / 360f * size.width
                    drawLine(Color.Black, Offset(x, 0f), Offset(x, size.height), 5.dp.toPx())
                    drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
                }
                Text(stringResource(R.string.preset_widget_opacity, (alpha * 100f / 255).roundToInt()), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = alpha.toFloat(),
                    onValueChange = {
                        alpha = it.roundToInt().coerceIn(0, 255)
                        setFromHsv()
                    },
                    valueRange = 0f..255f,
                )
                OutlinedTextField(
                    value = hex, onValueChange = ::setFromHex,
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.preset_widget_hex_label)) },
                    isError = parseHex(hex) == null,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(hex)) }, enabled = parseHex(hex) != null) {
                        Text(stringResource(R.string.preset_widget_copy))
                    }
                    TextButton(onClick = { clipboard.getText()?.text?.trim()?.let(::setFromHex) }) {
                        Text(stringResource(R.string.preset_widget_paste))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSelect(selected) }, enabled = parseHex(hex) != null) { Text(stringResource(R.string.preset_widget_apply)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.preset_widget_cancel)) } },
    )
}

@Composable
internal fun colorFieldTitle(key: String): String = stringResource(when (key) {
    "Text" -> R.string.preset_widget_text
    "Active text" -> R.string.preset_widget_active_text
    "Widget" -> R.string.preset_widget_widget
    "Active" -> R.string.preset_widget_active
    "Border" -> R.string.preset_widget_border
    else -> R.string.preset_widget_active_border
})
