package com.llsl.viper4android.widget

import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import android.view.HapticFeedbackConstants
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs

@Composable
fun PresetWidgetPreview(
    chosen: SnapshotStateList<Long>,
    names: Map<Long, String>,
    vertical: Boolean,
    gapDp: Int,
    outerInsetDp: Int,
    cornerRadiusDp: Int,
    borderWidthDp: Int,
    textColor: Int,
    textSizeSp: Int,
    textWeight: String,
    activeTextColor: Int,
    widgetColor: Int,
    activeColor: Int,
    borderColor: Int,
    activeBorderColor: Int,
    identityMode: String,
    identityText: String,
    activeId: Long? = chosen.firstOrNull(),
    reorderable: Boolean = true,
    missingLabel: String = stringResource(R.string.preset_widget_missing_preset),
) {
    val entries = chosen.toList()
    if (vertical) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(outerInsetDp.dp),
            verticalArrangement = Arrangement.spacedBy(gapDp.dp),
        ) {
            entries.forEach { id ->
                key(id) {
                    PreviewPresetButton(
                        id = id,
                        label = names[id] ?: missingLabel,
                        chosen = chosen,
                        reorderable = reorderable,
                        vertical = true,
                        gapDp = gapDp,
                        textColor = if (id == activeId) activeTextColor else textColor,
                        textSizeSp = textSizeSp,
                        textWeight = textWeight,
                        backgroundColor = if (id == activeId) activeColor else widgetColor,
                        borderColor = if (id == activeId) activeBorderColor else borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        borderWidthDp = borderWidthDp,
                        identity = if (identityMode == "custom") identityText.trim() else "ViPER",
                        showViperIcon = identityMode != "custom",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(outerInsetDp.dp),
            horizontalArrangement = Arrangement.spacedBy(gapDp.dp),
        ) {
            entries.forEach { id ->
                key(id) {
                    PreviewPresetButton(
                        id = id,
                        label = names[id] ?: missingLabel,
                        chosen = chosen,
                        reorderable = reorderable,
                        vertical = false,
                        gapDp = gapDp,
                        textColor = if (id == activeId) activeTextColor else textColor,
                        textSizeSp = textSizeSp,
                        textWeight = textWeight,
                        backgroundColor = if (id == activeId) activeColor else widgetColor,
                        borderColor = if (id == activeId) activeBorderColor else borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        borderWidthDp = borderWidthDp,
                        identity = if (identityMode == "custom") identityText.trim() else "ViPER",
                        showViperIcon = identityMode != "custom",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// A centred preset name needs equal clearance above and below it.
// Measure the actual text styles so larger labels and system font scaling
// increase preview height instead of overlapping the corner identity.
@Composable
internal fun previewTileMinHeight(
    label: String,
    textSizeSp: Int,
    textWeight: String,
    identity: String,
    showViperIcon: Boolean,
    cornerRadiusDp: Int,
    borderWidthDp: Int,
): Dp {
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current
    val density = LocalDensity.current
    val titleHeight = with(density) {
        measurer.measure(
            text = AnnotatedString(label.ifEmpty { " " }),
            style = style.copy(
                fontSize = textSizeSp.sp,
                fontWeight = if (textWeight == "bold") FontWeight.Bold else FontWeight.Normal,
                lineHeight = (textSizeSp * 1.25f).sp,
            ),
            softWrap = false,
            maxLines = 1,
        ).size.height.toDp()
    }
    val identityClearance = if (identity.isBlank()) {
        borderWidthDp.dp
    } else {
        val identityHeight = with(density) {
            measurer.measure(
                text = AnnotatedString(identity),
                style = style.copy(fontSize = 9.sp, lineHeight = 12.sp),
                softWrap = false,
                maxLines = 1,
            ).size.height.toDp()
        }
        identityTopInsetDp(cornerRadiusDp, borderWidthDp).dp +
            maxOf(identityHeight, if (showViperIcon) 10.dp else 0.dp) + 4.dp
    }
    return maxOf(
        56.dp,
        (cornerRadiusDp * 2).dp,
        titleHeight + 8.dp + identityClearance * 2,
    )
}

@Composable
private fun PreviewPresetButton(
    id: Long,
    label: String,
    chosen: SnapshotStateList<Long>,
    reorderable: Boolean,
    vertical: Boolean,
    gapDp: Int,
    textColor: Int,
    textSizeSp: Int,
    textWeight: String,
    backgroundColor: Int,
    borderColor: Int,
    cornerRadiusDp: Int,
    borderWidthDp: Int,
    identity: String,
    showViperIcon: Boolean,
    modifier: Modifier,
) {
    var dimensionPx by remember { mutableIntStateOf(1) }
    var dragPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val spacingPx = with(LocalDensity.current) { gapDp.dp.toPx() }
    val view = LocalView.current
    val minHeight = previewTileMinHeight(
        label, textSizeSp, textWeight, identity, showViperIcon, cornerRadiusDp, borderWidthDp,
    )

    Box(
        modifier =
            modifier
                .heightIn(min = minHeight)
                .onSizeChanged {
                    dimensionPx = if (vertical) it.height else it.width
                }.zIndex(if (dragging) 1f else 0f)
                .graphicsLayer {
                    if (dragging) {
                        if (vertical) translationY = dragPx else translationX = dragPx
                    }
                }.then(if (reorderable) Modifier.pointerInput(id, vertical, gapDp) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            dragging = true
                            dragPx = 0f
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        },
                        onDragEnd = {
                            dragging = false
                            dragPx = 0f
                        },
                        onDragCancel = {
                            dragging = false
                            dragPx = 0f
                        },
                        onDrag = { change, delta ->
                            change.consume()
                            dragPx += if (vertical) delta.y else delta.x
                            val extent = dimensionPx.coerceAtLeast(1) + spacingPx
                            if (abs(dragPx) >= extent * 0.55f) {
                                val from = chosen.indexOf(id)
                                val step = if (dragPx > 0) 1 else -1
                                val to = from + step
                                if (from >= 0 && to in chosen.indices) {
                                    chosen.removeAt(from)
                                    chosen.add(to, id)
                                    dragPx -= step * extent
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                } else {
                                    dragPx = 0f
                                }
                            }
                        },
                    )
                } else Modifier).then(if (borderWidthDp > 0) Modifier.border(
                    borderWidthDp.dp,
                    Color(borderColor),
                    RoundedCornerShape(cornerRadiusDp.dp),
                ) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.matchParentSize().padding(borderWidthDp.dp).background(
                Color(backgroundColor),
                RoundedCornerShape((cornerRadiusDp - borderWidthDp).coerceAtLeast(0).dp),
            ),
        )
        Text(
            label,
            modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
            color = Color(textColor),
            fontSize = textSizeSp.sp,
            lineHeight = (textSizeSp * 1.25f).sp,
            fontWeight = when (textWeight) {
                "bold" -> FontWeight.Bold
                else -> FontWeight.Normal
            },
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
                        tint = Color(textColor),
                    )
                }
                Text(
                    identity,
                    color = Color(textColor),
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
