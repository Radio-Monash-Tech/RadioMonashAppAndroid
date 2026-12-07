package com.radmon.radmonradio.ui.screens.statistics

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.max

@Composable
fun ListeningBarChart(
    buckets: List<ListeningStats.Bucket>,
    average: Double?,
    selection: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val measurer = rememberTextMeasurer()
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val currentSelection by rememberUpdatedState(selection)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // the bars grow up from zero when the chart appears (straight away with animations off)
    val growth = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val animationsOff = Settings.Global.getFloat(
            context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        ) == 0f
        if (animationsOff) growth.snapTo(1f) else growth.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
    }
    // a light tick as the selection moves
    LaunchedEffect(selection) {
        if (growth.value > 0f) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }

    // the month view has 28-31 thin bars
    val isDense = buckets.size > 12
    // the chart's top, at least an hour so a few minutes doesn't fill it
    val maxValue = max(max(buckets.maxOfOrNull { it.seconds } ?: 0.0, average ?: 0.0), 3600.0)
    // a short stub for empty days so the bars read as a timeline
    val stub = maxValue * 0.027
    // gridline spacing: the first step that gives four lines or fewer
    val gridStep = listOf(0.5, 1.0, 2.0, 3.0, 6.0, 12.0, 24.0, 48.0, 100.0)
        .map { it * 3600 }
        .firstOrNull { maxValue / it <= 4 } ?: (100.0 * 3600)

    val axisStyle = typography.labelSmall.copy(color = cs.onSurfaceVariant)
    val selectedAxisStyle = axisStyle.copy(color = cs.onSurface, fontWeight = FontWeight.SemiBold)
    val averageStyle = typography.labelSmall.copy(color = cs.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
    val calloutTitleStyle = typography.labelSmall.copy(color = cs.onSurfaceVariant)
    val calloutValueStyle = typography.titleSmall.copy(color = cs.onSurface, fontWeight = FontWeight.SemiBold)
    val cardColor = cs.surfaceContainerHigh

    // TalkBack: the selected bar, with actions to move between bars
    val selected = buckets.getOrNull(selection)
    val description = selected?.let { "Listening chart. ${it.title}, ${formatListening(it.seconds)}" } ?: "Listening chart"

    Canvas(
        modifier
            .fillMaxWidth()
            .height(290.dp)
            .semantics {
                contentDescription = description
                customActions = listOf(
                    CustomAccessibilityAction("Previous") {
                        (currentSelection - 1).takeIf { it >= 0 }?.let { currentOnSelect(it); true } ?: false
                    },
                    CustomAccessibilityAction("Next") {
                        (currentSelection + 1).takeIf { it < buckets.size && !buckets[it].isFuture }
                            ?.let { currentOnSelect(it); true } ?: false
                    }
                )
            }
            .pointerInput(buckets) {
                detectTapGestures { offset ->
                    pick(offset.x, size.width - Y_AXIS_WIDTH.dp.toPx(), buckets, currentSelection, currentOnSelect)
                }
            }
            .pointerInput(buckets) {
                detectHorizontalDragGestures { change, _ ->
                    pick(change.position.x, size.width - Y_AXIS_WIDTH.dp.toPx(), buckets, currentSelection, currentOnSelect)
                }
            }
    ) {
        val calloutSpace = 54.dp.toPx()
        val xAxisHeight = 22.dp.toPx()
        val yAxisWidth = Y_AXIS_WIDTH.dp.toPx()
        val plotTop = calloutSpace
        val plotBottom = size.height - xAxisHeight
        val plotWidth = size.width - yAxisWidth
        val plotHeight = plotBottom - plotTop
        fun y(seconds: Double) = plotBottom - (seconds / maxValue).toFloat() * plotHeight
        val slot = plotWidth / buckets.size.coerceAtLeast(1)
        val barWidth = slot * if (isDense) 0.75f else 0.7f

        // hour gridlines, labelled on the right
        var line = 0.0
        while (line <= maxValue + 1) {
            val ly = y(line)
            drawLine(cs.outlineVariant, Offset(0f, ly), Offset(plotWidth, ly), strokeWidth = 0.5.dp.toPx())
            if (line > 0) {
                val label = if (line < 3600) "${(line / 60).toInt()}m" else "${(line / 3600).toInt()}h"
                val measured = measurer.measure(label, axisStyle)
                drawText(measured, topLeft = Offset(plotWidth + 6.dp.toPx(), ly - measured.size.height / 2f))
            }
            line += gridStep
        }

        // a faint line behind the selected bar
        val selectedCenter = slot * selection + slot / 2
        if (selected != null) {
            drawLine(cs.primary.copy(alpha = 0.25f), Offset(selectedCenter, plotTop - 6.dp.toPx()), Offset(selectedCenter, plotBottom), 1.dp.toPx())
        }

        // the bars: grey when empty, full accent when selected, faded accent otherwise
        val topRadius = (if (isDense) 3 else 5).dp.toPx()
        val bottomRadius = 3.dp.toPx()
        buckets.forEachIndexed { index, bucket ->
            val value = if (bucket.seconds > 0) max(bucket.seconds, stub) else stub
            val top = plotBottom - (plotBottom - y(value)) * growth.value
            val left = slot * index + (slot - barWidth) / 2
            val color = when {
                bucket.seconds <= 0 -> cs.surfaceContainerHighest
                index == selection -> cs.primary
                else -> cs.primary.copy(alpha = 0.4f)
            }
            drawBar(left, top, barWidth, plotBottom - top, topRadius, bottomRadius, color)

            // day or month letters along the bottom
            if (bucket.axisLabel.isNotEmpty()) {
                val measured = measurer.measure(bucket.axisLabel, if (index == selection) selectedAxisStyle else axisStyle)
                drawText(measured, topLeft = Offset(slot * index + (slot - measured.size.width) / 2, plotBottom + 4.dp.toPx()))
            }
        }

        // dashed average line, labelled on its left end
        if (average != null) {
            val ay = y(average)
            drawLine(
                cs.onSurfaceVariant, Offset(0f, ay), Offset(plotWidth, ay), 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
            )
            val measured = measurer.measure("avg ${formatListening(average)}", averageStyle)
            val pad = 5.dp.toPx()
            val labelTop = ay - measured.size.height - 4.dp.toPx() - 2.dp.toPx()
            drawRoundRect(
                cardColor, Offset(0f, labelTop),
                Size(measured.size.width + pad * 2, measured.size.height + 2.dp.toPx()),
                CornerRadius(4.dp.toPx())
            )
            drawText(measured, topLeft = Offset(pad, labelTop + 1.dp.toPx()))
        }

        // "Thursday / 48m" above the selected bar, kept inside the chart
        if (selected != null) {
            val title = measurer.measure(selected.title, calloutTitleStyle)
            val value = measurer.measure(formatListening(selected.seconds), calloutValueStyle)
            val padX = 10.dp.toPx()
            val padY = 6.dp.toPx()
            val width = max(title.size.width, value.size.width) + padX * 2
            val height = title.size.height + value.size.height + padY * 2
            val left = (selectedCenter - width / 2).coerceIn(0f, (size.width - width).coerceAtLeast(0f))
            val top = plotTop - 6.dp.toPx() - height
            drawRoundRect(cs.surfaceContainerHighest, Offset(left, top), Size(width, height), CornerRadius(10.dp.toPx()))
            drawText(title, topLeft = Offset(left + padX, top + padY))
            drawText(value, topLeft = Offset(left + padX, top + padY + title.size.height))
        }
    }
}

private const val Y_AXIS_WIDTH = 32

// the bar under x (the y-axis labels sit to the right of plotWidth); ignores future bars and the one already selected
private fun pick(
    x: Float,
    plotWidth: Float,
    buckets: List<ListeningStats.Bucket>,
    selection: Int,
    onSelect: (Int) -> Unit
) {
    if (buckets.isEmpty() || plotWidth <= 0f) return
    val index = (x / (plotWidth / buckets.size)).toInt().coerceIn(0, buckets.size - 1)
    if (!buckets[index].isFuture && index != selection) onSelect(index)
}

// rounder tops than bottoms, as on iOS
private fun DrawScope.drawBar(left: Float, top: Float, width: Float, height: Float, topRadius: Float, bottomRadius: Float, color: Color) {
    if (height <= 0f) return
    val tr = minOf(topRadius, width / 2, height / 2)
    val br = minOf(bottomRadius, width / 2, height / 2)
    val path = Path().apply {
        addRoundRect(
            RoundRect(
                left, top, left + width, top + height,
                topLeftCornerRadius = CornerRadius(tr), topRightCornerRadius = CornerRadius(tr),
                bottomRightCornerRadius = CornerRadius(br), bottomLeftCornerRadius = CornerRadius(br)
            )
        )
    }
    drawPath(path, color)
}
