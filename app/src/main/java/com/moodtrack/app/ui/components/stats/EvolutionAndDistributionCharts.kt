package com.moodtrack.app.ui.components.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max

data class ChartPoint(
    val label: String,
    val value: Float,
    val detailText: String = label
)

private val EVOLUTION_Y_TICKS = listOf(10, 8, 6, 4, 2, 0)

@Composable
fun EvolutionLineChart(
    points: List<ChartPoint>,
    lineColor: Color,
    gridColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
    isFullscreen: Boolean = false,
    selectedIndex: Int? = null,
    onPointSelected: ((Int?) -> Unit)? = null,
    autoScrollKey: Any? = null
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val yTickStyle = remember(labelColor, isFullscreen) {
        TextStyle(
            fontSize = if (isFullscreen) 11.sp else 10.sp,
            color = labelColor
        )
    }
    val xLabelStyle = remember(labelColor, isFullscreen) {
        TextStyle(
            fontSize = if (isFullscreen) 11.sp else 10.sp,
            color = labelColor
        )
    }

    val measuredYTicks = remember(textMeasurer, yTickStyle) {
        EVOLUTION_Y_TICKS.map { level ->
            level to textMeasurer.measure(text = "$level", style = yTickStyle)
        }
    }

    val maxTickWidthPx = remember(measuredYTicks) {
        measuredYTicks.maxOf { it.second.size.width }
    }
    val yAxisWidthDp = with(density) { (maxTickWidthPx / density.density).dp + 10.dp }
    val topPadDp = 12.dp
    val xAxisHeightDp = if (isFullscreen) 24.dp else 20.dp
    val bottomPadDp = 6.dp + xAxisHeightDp
    val stepDp = if (isFullscreen) 68.dp else 52.dp
    val horizontalPadDp = if (isFullscreen) 24.dp else 18.dp

    val stepPx = with(density) { stepDp.toPx() }
    val minLabelGapPx = with(density) { (if (isFullscreen) 84.dp else 72.dp).toPx() }
    val labelStride = remember(points.size, stepPx, minLabelGapPx) {
        if (points.size <= 1) 1 else max(1, ceil(minLabelGapPx / stepPx).toInt())
    }

    val measuredXLabels = remember(points, labelStride, xLabelStyle, textMeasurer) {
        if (points.isEmpty()) {
            emptyMap()
        } else {
            val indicesToMeasure = buildSet {
                for (i in points.indices step labelStride) {
                    add(i)
                }
                add(points.lastIndex)
            }
            val map = HashMap<Int, TextLayoutResult>(indicesToMeasure.size)
            for (idx in indicesToMeasure) {
                map[idx] = textMeasurer.measure(text = points[idx].label, style = xLabelStyle)
            }
            map
        }
    }

    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val scrollState = rememberScrollState()
    var lastAutoScrolledKey by remember { mutableStateOf<Any?>(null) }
    val targetAutoScrollKey = Triple(autoScrollKey, points.size, isFullscreen)

    LaunchedEffect(targetAutoScrollKey, scrollState.maxValue) {
        val maxVal = scrollState.maxValue
        if (maxVal in 0 until Int.MAX_VALUE && lastAutoScrolledKey != targetAutoScrollKey) {
            scrollState.scrollTo(maxVal)
            lastAutoScrolledKey = targetAutoScrollKey
        }
    }

    Row(modifier = modifier) {
        // Fixed Y-axis column so scale remains visible during horizontal scroll
        Canvas(
            modifier = Modifier
                .width(yAxisWidthDp)
                .fillMaxHeight()
        ) {
            val w = size.width
            val h = size.height
            val topPad = topPadDp.toPx()
            val bottomPad = bottomPadDp.toPx()
            val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)
            val tickRightEdge = w - 6.dp.toPx()

            measuredYTicks.forEach { (level, measured) ->
                val y = topPad + (1f - level / 10f) * chartH
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        x = (tickRightEdge - measured.size.width).coerceAtLeast(0f),
                        y = (y - measured.size.height / 2f).coerceIn(
                            0f,
                            (h - measured.size.height).coerceAtLeast(0f)
                        )
                    )
                )
            }
        }

        // Horizontally scrollable plot + aligned X-axis labels
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            val viewportWidthDp = maxWidth
            val requiredWidthDp = if (points.size <= 1) {
                viewportWidthDp
            } else {
                horizontalPadDp * 2 + stepDp * (points.size - 1)
            }
            val canvasWidthDp = maxOf(viewportWidthDp, requiredWidthDp)
            val tapThresholdPx = with(density) { 26.dp.toPx() }

            Canvas(
                modifier = Modifier
                    .horizontalScroll(scrollState)
                    .width(canvasWidthDp)
                    .fillMaxHeight()
                    .pointerInput(points, canvasWidthDp, horizontalPadDp, onPointSelected, selectedIndex) {
                        if (onPointSelected == null || points.isEmpty()) return@pointerInput
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat()
                            val hPad = horizontalPadDp.toPx()
                            val usableW = (w - hPad * 2f).coerceAtLeast(1f)
                            var bestIdx = -1
                            var bestDist = Float.MAX_VALUE
                            for (idx in points.indices) {
                                val x = if (points.size == 1) {
                                    w / 2f
                                } else {
                                    hPad + (idx.toFloat() / (points.size - 1)) * usableW
                                }
                                val dist = abs(tapOffset.x - x)
                                if (dist < bestDist) {
                                    bestDist = dist
                                    bestIdx = idx
                                }
                            }
                            if (bestIdx >= 0 && bestDist <= tapThresholdPx) {
                                onPointSelected(if (selectedIndex == bestIdx) null else bestIdx)
                            } else {
                                onPointSelected(null)
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val topPad = topPadDp.toPx()
                val bottomPad = bottomPadDp.toPx()
                val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)
                val chartBottom = h - bottomPad
                val hPad = horizontalPadDp.toPx()
                val usableW = (w - hPad * 2f).coerceAtLeast(1f)

                EVOLUTION_Y_TICKS.forEach { level ->
                    val y = topPad + (1f - level / 10f) * chartH
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (isFullscreen) 1.8f else 1.5f
                    )
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = if (points.size == 1) {
                        w / 2f
                    } else {
                        hPad + (idx.toFloat() / (points.size - 1)) * usableW
                    }
                    val y = topPad + (1f - (pt.value / 10f).coerceIn(0f, 1f)) * chartH
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    linePath.reset()
                    linePath.moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val cx = (prev.x + curr.x) / 2f
                        linePath.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                    }

                    fillPath.reset()
                    fillPath.addPath(linePath)
                    fillPath.lineTo(coords.last().x, chartBottom)
                    fillPath.lineTo(coords.first().x, chartBottom)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent),
                            startY = topPad,
                            endY = chartBottom
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = if (isFullscreen) 7f else 6f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                if (selectedIndex != null && selectedIndex in coords.indices) {
                    val selectedCoord = coords[selectedIndex]
                    drawLine(
                        color = lineColor.copy(alpha = 0.35f),
                        start = Offset(selectedCoord.x, topPad),
                        end = Offset(selectedCoord.x, chartBottom),
                        strokeWidth = 3f
                    )
                }

                coords.forEachIndexed { idx, pt ->
                    val isSelected = idx == selectedIndex
                    if (isSelected) {
                        drawCircle(color = lineColor.copy(alpha = 0.24f), radius = 16f, center = pt)
                    }
                    drawCircle(
                        color = Color.White,
                        radius = if (isSelected) 10f else if (isFullscreen) 8.5f else 7.5f,
                        center = pt
                    )
                    drawCircle(
                        color = lineColor,
                        radius = if (isSelected) 6.5f else if (isFullscreen) 5.5f else 4.8f,
                        center = pt
                    )
                }

                // Draw aligned X-axis labels without overlapping
                val labelTopY = chartBottom + 6.dp.toPx()
                val minTextSpacing = 12.dp.toPx()
                var lastDrawnRight = Float.NEGATIVE_INFINITY
                val sortedLabelIndices = measuredXLabels.keys.sorted()
                for (i in sortedLabelIndices.indices) {
                    val idx = sortedLabelIndices[i]
                    val layout = measuredXLabels[idx] ?: continue
                    val centerX = coords.getOrNull(idx)?.x ?: continue
                    val labelLeft = (centerX - layout.size.width / 2f)
                        .coerceIn(2f, (w - layout.size.width - 2f).coerceAtLeast(2f))
                    val isLast = idx == points.lastIndex
                    val overlapsPrev = labelLeft < lastDrawnRight + minTextSpacing
                    // Always prefer the last label unless it collides immediately with previous;
                    // if there's an adjacent non-last label right before last, skip drawing that earlier one by checking lookahead.
                    val nextIdx = sortedLabelIndices.getOrNull(i + 1)
                    val collidesWithNextLast = if (nextIdx == points.lastIndex && !isLast) {
                        val lastLayout = measuredXLabels[nextIdx]
                        val lastCenterX = coords.getOrNull(nextIdx)?.x ?: 0f
                        if (lastLayout != null) {
                            val lastLeft = (lastCenterX - lastLayout.size.width / 2f)
                                .coerceIn(2f, (w - lastLayout.size.width - 2f).coerceAtLeast(2f))
                            (labelLeft + layout.size.width + minTextSpacing) > lastLeft
                        } else false
                    } else false

                    if (!overlapsPrev && !collidesWithNextLast) {
                        drawText(
                            textLayoutResult = layout,
                            topLeft = Offset(
                                x = labelLeft,
                                y = labelTopY.coerceAtMost((h - layout.size.height).coerceAtLeast(0f))
                            )
                        )
                        lastDrawnRight = labelLeft + layout.size.width
                    }
                }
            }
        }
    }
}

@Composable
fun MoodDonutChart(
    slices: List<Pair<Int, Color>>,
    emptyColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val total = slices.sumOf { it.first }
        val strokeWidth = 28f
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)

        if (total == 0) {
            drawArc(
                color = emptyColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )
        } else {
            var startAngle = -90f
            slices.forEach { (count, color) ->
                if (count > 0) {
                    val sweep = (count.toFloat() / total) * 360f
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
        }
    }
}
