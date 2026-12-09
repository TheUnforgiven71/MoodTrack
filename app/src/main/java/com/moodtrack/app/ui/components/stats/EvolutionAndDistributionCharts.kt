package com.moodtrack.app.ui.components.stats

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp

data class ChartPoint(val label: String, val value: Float)

private val EVOLUTION_Y_TICKS = listOf(10, 8, 6, 4, 2, 0)

@Composable
fun EvolutionLineChart(
    points: List<ChartPoint>,
    lineColor: Color,
    gridColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val measuredTicks = remember(textMeasurer, labelColor) {
        EVOLUTION_Y_TICKS.map { level ->
            level to textMeasurer.measure(
                text = "$level",
                style = TextStyle(fontSize = 10.sp, color = labelColor)
            )
        }
    }
    val linePath = remember { Path() }
    val fillPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val maxLabelWidth = measuredTicks.maxOf { it.second.size.width }.toFloat()
        val leftPad = maxLabelWidth + 16f
        val rightPad = 12f
        val topPad = 14f
        val bottomPad = 14f
        val chartW = (w - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)

        measuredTicks.forEach { (level, measured) ->
            val y = topPad + (1f - level / 10f) * chartH
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(w - rightPad, y),
                strokeWidth = 1.5f
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = (leftPad - 10f - measured.size.width).coerceAtLeast(0f),
                    y = (y - measured.size.height / 2f).coerceIn(0f, (h - measured.size.height).coerceAtLeast(0f))
                )
            )
        }

        val coords = points.mapIndexed { idx, pt ->
            val x = if (points.size == 1) {
                leftPad + chartW / 2f
            } else {
                leftPad + (idx.toFloat() / (points.size - 1)) * chartW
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
            fillPath.lineTo(coords.last().x, h - bottomPad)
            fillPath.lineTo(coords.first().x, h - bottomPad)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent),
                    startY = topPad,
                    endY = h - bottomPad
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        coords.forEach { pt ->
            drawCircle(color = Color.White, radius = 8f, center = pt)
            drawCircle(color = lineColor, radius = 5f, center = pt)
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
