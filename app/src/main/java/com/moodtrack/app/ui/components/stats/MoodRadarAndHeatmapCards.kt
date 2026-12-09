package com.moodtrack.app.ui.components.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodtrack.app.R
import com.moodtrack.app.data.MoodEntry
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

private enum class SpiderDimension {
    WEEKDAYS, ACTIVITY, PLACE, PEOPLE
}

data class CorrelationItem(val label: String, val avg: Double, val count: Int)
data class HourlyBucket(val hour: Int, val count: Int, val avgScore: Double?)

private data class SpiderAxis(
    val label: String,
    val shortLabel: String,
    val avg: Double,
    val count: Int,
    val hasData: Boolean
)

private val HEAT_STOPS = listOf(
    Color(0xFFDDD6FE),
    Color(0xFFA78BFA),
    Color(0xFF7C3AED),
    Color(0xFF5B21B6)
)

private val SCORE_LEGEND_ITEMS = listOf(
    "8–10" to Color(0xFF10B981),
    "6–7" to Color(0xFF3B82F6),
    "4–5" to Color(0xFFF59E0B),
    "1–3" to Color(0xFFEF4444)
)

private val SPIDER_LEVELS = listOf(2, 4, 6, 8, 10)
private val SPIDER_SCALE_MARKERS = listOf(2, 6, 10)

fun computeCorrelations(
    entries: List<MoodEntry>,
    selector: (MoodEntry) -> String
): List<CorrelationItem> {
    return entries
        .filter { selector(it).isNotBlank() }
        .groupBy { selector(it) }
        .map { (key, list) ->
            CorrelationItem(key, list.map { it.score }.average(), list.size)
        }
        .sortedByDescending { it.avg }
}

@Composable
fun DailyActivityHeatmapCard(
    buckets: List<HourlyBucket>,
    hasEntries: Boolean
) {
    var selectedHour by remember(buckets) { mutableStateOf<Int?>(null) }
    val maxCount = remember(buckets) { buckets.maxOfOrNull { it.count } ?: 0 }
    val activeHoursCount = remember(buckets) { buckets.count { it.count > 0 } }
    val peakHour = remember(buckets, maxCount) {
        if (maxCount == 0) null
        else buckets.filter { it.count == maxCount }.maxByOrNull { it.avgScore ?: -1.0 }?.hour
    }

    val activeHour = selectedHour ?: peakHour
    val activeBucket = activeHour?.let { buckets.getOrNull(it) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.daily_activity_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.daily_activity_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (maxCount > 0) {
                    Text(
                        text = "$activeHoursCount/24h",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (!hasEntries) {
                Text(
                    text = stringResource(R.string.no_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(248.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "00h",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                    Text(
                        text = "12h",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                    Text(
                        text = "18h",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 8.dp)
                    )
                    Text(
                        text = "06h",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 8.dp)
                    )

                    DailyActivityHeatmapCanvas(
                        buckets = buckets,
                        maxCount = maxCount,
                        selectedHour = activeHour,
                        emptyColor = MaterialTheme.colorScheme.surfaceVariant,
                        guideColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                        accentStroke = Color(0xFFF59E0B),
                        onHourSelected = { tapped ->
                            selectedHour = if (selectedHour == tapped) null else tapped
                        },
                        modifier = Modifier.size(204.dp)
                    )

                    activeBucket?.let { bucket ->
                        val nextH = (bucket.hour + 1) % 24
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (selectedHour != null) {
                                    String.format(Locale.US, "%02d:00–%02d:00", bucket.hour, nextH)
                                } else {
                                    stringResource(R.string.peak_hour_label)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (selectedHour != null) {
                                    "${bucket.count}x"
                                } else {
                                    String.format(Locale.US, "%02dh–%02dh", bucket.hour, nextH)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bucket.avgScore?.let { avg ->
                                    if (selectedHour != null) {
                                        String.format(Locale.US, "%.1f/10", avg)
                                    } else {
                                        String.format(Locale.US, "%dx · %.1f/10", bucket.count, avg)
                                    }
                                } ?: stringResource(R.string.no_data),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedHour?.let { h ->
                            String.format(Locale.US, "%02d:00–%02d:00", h, (h + 1) % 24)
                        } ?: stringResource(R.string.tap_hour_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.heat_less),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        HEAT_STOPS.forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(color)
                            )
                        }
                        Text(
                            text = stringResource(R.string.heat_more),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyActivityHeatmapCanvas(
    buckets: List<HourlyBucket>,
    maxCount: Int,
    selectedHour: Int?,
    emptyColor: Color,
    guideColor: Color,
    accentStroke: Color,
    onHourSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.pointerInput(buckets) {
            detectTapGestures { offset ->
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dx = offset.x - cx
                val dy = offset.y - cy
                val dist = sqrt(dx * dx + dy * dy)
                val minR = size.width.coerceAtMost(size.height) * 0.22f
                val maxR = size.width.coerceAtMost(size.height) * 0.50f
                if (dist in minR..maxR) {
                    var angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                    if (angleDeg < 0f) angleDeg += 360f
                    val tappedHour = (angleDeg / 15f).toInt().coerceIn(0, 23)
                    onHourSelected(tappedHour)
                }
            }
        }
    ) {
        val minDim = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f
        val innerR = minDim * 0.24f
        val baseThick = minDim * 0.085f
        val maxExtraThick = minDim * 0.115f
        val outerGuideR = innerR + baseThick + maxExtraThick + 4f

        drawCircle(
            color = guideColor,
            radius = outerGuideR,
            center = Offset(cx, cy),
            style = Stroke(
                width = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )
        )

        for (h in 0 until 24 step 3) {
            val rad = ((h * 15f - 90f) * (PI / 180.0))
            val r1 = outerGuideR - 4f
            val r2 = outerGuideR + 4f
            drawLine(
                color = guideColor,
                start = Offset(cx + (cos(rad) * r1).toFloat(), cy + (sin(rad) * r1).toFloat()),
                end = Offset(cx + (cos(rad) * r2).toFloat(), cy + (sin(rad) * r2).toFloat()),
                strokeWidth = if (h % 6 == 0) 3f else 1.5f
            )
        }

        buckets.forEach { b ->
            val ratio = if (maxCount > 0 && b.count > 0) b.count.toFloat() / maxCount.toFloat() else 0f
            val thickness = if (b.count > 0) baseThick + 4f + ratio * maxExtraThick else baseThick * 0.85f
            val midR = innerR + thickness / 2f
            val startAngle = -90f + b.hour * 15f + 1.2f
            val sweepAngle = 12.6f

            val sectorColor = if (b.count == 0) {
                emptyColor
            } else {
                when {
                    ratio < 0.34f -> lerp(Color(0xFFDDD6FE), Color(0xFFA78BFA), ratio / 0.34f)
                    ratio < 0.67f -> lerp(Color(0xFFA78BFA), Color(0xFF7C3AED), (ratio - 0.34f) / 0.33f)
                    else -> lerp(Color(0xFF7C3AED), Color(0xFF5B21B6), (ratio - 0.67f) / 0.33f)
                }
            }

            drawArc(
                color = sectorColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(cx - midR, cy - midR),
                size = Size(midR * 2f, midR * 2f),
                style = Stroke(width = thickness, cap = StrokeCap.Butt)
            )

            if (selectedHour == b.hour) {
                val outerEdgeR = innerR + thickness
                drawArc(
                    color = accentStroke,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(cx - outerEdgeR, cy - outerEdgeR),
                    size = Size(outerEdgeR * 2f, outerEdgeR * 2f),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun MoodSpiderCard(
    weekdayLabels: List<String>,
    weekdayStats: List<Pair<Double?, Int>>,
    actCorrelations: List<CorrelationItem>,
    placeCorrelations: List<CorrelationItem>,
    peopleCorrelations: List<CorrelationItem>,
    hasEntries: Boolean
) {
    var dimension by remember { mutableStateOf(SpiderDimension.WEEKDAYS) }
    var selectedAxisIdx by remember(dimension, weekdayStats, actCorrelations, placeCorrelations, peopleCorrelations) {
        mutableStateOf<Int?>(null)
    }

    val axes = remember(dimension, weekdayLabels, weekdayStats, actCorrelations, placeCorrelations, peopleCorrelations) {
        when (dimension) {
            SpiderDimension.WEEKDAYS -> weekdayLabels.mapIndexed { idx, dayName ->
                val (avg, count) = weekdayStats[idx]
                SpiderAxis(
                    label = dayName,
                    shortLabel = dayName.take(3),
                    avg = avg ?: 0.0,
                    count = count,
                    hasData = count > 0
                )
            }
            SpiderDimension.ACTIVITY -> actCorrelations.toSpiderAxes()
            SpiderDimension.PLACE -> placeCorrelations.toSpiderAxes()
            SpiderDimension.PEOPLE -> peopleCorrelations.toSpiderAxes()
        }
    }

    val bestAxis = remember(axes) {
        axes.filter { it.hasData }.maxByOrNull { it.avg }
    }
    val inspectedAxis = selectedAxisIdx?.let { axes.getOrNull(it) } ?: bestAxis

    val dimWeekdaysLabel = stringResource(R.string.spider_dim_weekdays)
    val dimActivityLabel = stringResource(R.string.spider_dim_activity)
    val dimPlaceLabel = stringResource(R.string.spider_dim_place)
    val dimPeopleLabel = stringResource(R.string.spider_dim_people)
    val dimensionOptions = remember(dimWeekdaysLabel, dimActivityLabel, dimPlaceLabel, dimPeopleLabel) {
        listOf(
            SpiderDimension.WEEKDAYS to dimWeekdaysLabel,
            SpiderDimension.ACTIVITY to dimActivityLabel,
            SpiderDimension.PLACE to dimPlaceLabel,
            SpiderDimension.PEOPLE to dimPeopleLabel
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.TrackChanges,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = stringResource(R.string.spider_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.spider_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                dimensionOptions.forEach { (dim, label) ->
                    FilterChip(
                        selected = dimension == dim,
                        onClick = { dimension = dim },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }

            when {
                !hasEntries -> {
                    Text(
                        text = stringResource(R.string.no_data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                axes.size < 3 -> {
                    Text(
                        text = stringResource(R.string.spider_min_axes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        MoodSpiderCanvas(
                            axes = axes,
                            selectedIndex = selectedAxisIdx,
                            primaryColor = MaterialTheme.colorScheme.primary,
                            webColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            mutedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            accentColor = Color(0xFFF59E0B),
                            onAxisTapped = { idx ->
                                selectedAxisIdx = if (selectedAxisIdx == idx) null else idx
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(248.dp)
                        )
                    }

                    inspectedAxis?.let { axis ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SCORE_LEGEND_ITEMS.forEachIndexed { idx, (label, dotColor) ->
                                if (idx > 0) Spacer(modifier = Modifier.width(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedAxisIdx != null) {
                                    axis.label
                                } else {
                                    "${stringResource(R.string.spider_top_axis)}: ${axis.label}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (axis.hasData) {
                                    String.format(Locale.US, "%.1f/10 · %dx", axis.avg, axis.count)
                                } else {
                                    stringResource(R.string.no_data)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (axis.hasData) spiderScoreColor(axis.avg) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun List<CorrelationItem>.toSpiderAxes(): List<SpiderAxis> =
    sortedByDescending { it.count }
        .take(8)
        .map { item ->
            SpiderAxis(
                label = item.label,
                shortLabel = if (item.label.length > 9) "${item.label.take(8)}…" else item.label,
                avg = item.avg,
                count = item.count,
                hasData = true
            )
        }

private fun spiderScoreColor(score: Double): Color = when {
    score >= 8.0 -> Color(0xFF10B981)
    score >= 6.0 -> Color(0xFF3B82F6)
    score >= 4.0 -> Color(0xFFF59E0B)
    else -> Color(0xFFEF4444)
}

private fun spiderRingColor(level: Int): Color = when {
    level >= 8 -> Color(0xFF10B981)
    level >= 6 -> Color(0xFF3B82F6)
    level >= 4 -> Color(0xFFF59E0B)
    else -> Color(0xFFEF4444)
}

@Composable
private fun MoodSpiderCanvas(
    axes: List<SpiderAxis>,
    selectedIndex: Int?,
    primaryColor: Color,
    webColor: Color,
    labelColor: Color,
    mutedColor: Color,
    accentColor: Color,
    onAxisTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val measuredScaleMarkers = remember(textMeasurer, mutedColor) {
        SPIDER_SCALE_MARKERS.map { lvl ->
            lvl to textMeasurer.measure(
                text = "$lvl",
                style = TextStyle(fontSize = 9.sp, color = mutedColor)
            )
        }
    }
    val measuredAxisLabels = remember(textMeasurer, axes, selectedIndex, primaryColor, labelColor) {
        axes.mapIndexed { i, axis ->
            val isSelected = selectedIndex == i
            val axisColor = when {
                isSelected && axis.hasData -> spiderScoreColor(axis.avg)
                isSelected -> primaryColor
                else -> labelColor
            }
            textMeasurer.measure(
                text = axis.shortLabel,
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = axisColor
                )
            )
        }
    }
    val ringPath = remember { Path() }
    val dataPath = remember { Path() }

    Canvas(
        modifier = modifier.pointerInput(axes) {
            detectTapGestures { offset ->
                if (axes.size < 3) return@detectTapGestures
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = (size.width.coerceAtMost(size.height) * 0.34f).coerceAtLeast(1f)
                val angleSlice = (2.0 * PI) / axes.size
                var bestIdx = -1
                var bestDist = Float.MAX_VALUE
                axes.forEachIndexed { i, axis ->
                    val angle = i * angleSlice - PI / 2.0
                    val r = ((axis.avg / 10.0).toFloat().coerceIn(0f, 1f)) * maxR
                    val vx = cx + (cos(angle) * r).toFloat()
                    val vy = cy + (sin(angle) * r).toFloat()
                    val d = hypot(offset.x - vx, offset.y - vy)
                    if (d < bestDist) {
                        bestDist = d
                        bestIdx = i
                    }
                }
                if (bestIdx >= 0 && bestDist <= 64f) {
                    onAxisTapped(bestIdx)
                }
            }
        }
    ) {
        if (axes.size < 3) return@Canvas
        val n = axes.size
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension * 0.34f
        val labelR = maxR + 26f
        val angleSlice = (2.0 * PI) / n

        SPIDER_LEVELS.forEach { lvl ->
            val r = (lvl / 10f) * maxR
            ringPath.reset()
            for (i in 0 until n) {
                val angle = i * angleSlice - PI / 2.0
                val x = cx + (cos(angle) * r).toFloat()
                val y = cy + (sin(angle) * r).toFloat()
                if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
            }
            ringPath.close()
            val ringColor = spiderRingColor(lvl).copy(alpha = if (lvl == 10) 0.45f else 0.28f)
            drawPath(
                path = ringPath,
                color = ringColor,
                style = Stroke(
                    width = if (lvl == 10) 2.2f else 1.4f,
                    pathEffect = if (lvl < 10) PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f) else null
                )
            )
        }

        axes.forEachIndexed { i, axis ->
            val angle = i * angleSlice - PI / 2.0
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            val endX = cx + cosA * maxR
            val endY = cy + sinA * maxR
            val isSelected = selectedIndex == i
            val axisScoreColor = if (axis.hasData) spiderScoreColor(axis.avg) else accentColor

            drawLine(
                color = if (isSelected) axisScoreColor else webColor,
                start = Offset(cx, cy),
                end = Offset(endX, endY),
                strokeWidth = if (isSelected) 2.5f else 1.5f
            )

            val measured = measuredAxisLabels[i]
            val lx = cx + cosA * labelR - measured.size.width / 2f
            val ly = cy + sinA * labelR - measured.size.height / 2f
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = lx.coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f)),
                    y = ly.coerceIn(0f, (size.height - measured.size.height).coerceAtLeast(0f))
                )
            )
        }

        measuredScaleMarkers.forEach { (lvl, measured) ->
            val y = cy - (lvl / 10f) * maxR
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(cx + 4f, y - measured.size.height / 2f)
            )
        }

        val vertices = axes.mapIndexed { i, axis ->
            val angle = i * angleSlice - PI / 2.0
            val r = ((axis.avg / 10.0).toFloat().coerceIn(0f, 1f)) * maxR
            Offset(cx + (cos(angle) * r).toFloat(), cy + (sin(angle) * r).toFloat())
        }

        dataPath.reset()
        vertices.forEachIndexed { idx, pt ->
            if (idx == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
        }
        dataPath.close()

        val fillBrush = Brush.radialGradient(
            0.0f to Color(0xFFEF4444).copy(alpha = 0.28f),
            0.38f to Color(0xFFEF4444).copy(alpha = 0.26f),
            0.48f to Color(0xFFF59E0B).copy(alpha = 0.26f),
            0.66f to Color(0xFF3B82F6).copy(alpha = 0.28f),
            0.84f to Color(0xFF10B981).copy(alpha = 0.32f),
            1.0f to Color(0xFF10B981).copy(alpha = 0.36f),
            center = Offset(cx, cy),
            radius = maxR.coerceAtLeast(1f)
        )
        val strokeBrush = Brush.radialGradient(
            0.0f to Color(0xFFEF4444),
            0.38f to Color(0xFFEF4444),
            0.48f to Color(0xFFF59E0B),
            0.66f to Color(0xFF3B82F6),
            0.84f to Color(0xFF10B981),
            1.0f to Color(0xFF10B981),
            center = Offset(cx, cy),
            radius = maxR.coerceAtLeast(1f)
        )

        drawPath(path = dataPath, brush = fillBrush)
        drawPath(
            path = dataPath,
            brush = strokeBrush,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        vertices.forEachIndexed { i, pt ->
            val axis = axes[i]
            val isSelected = selectedIndex == i
            if (axis.hasData) {
                val nodeColor = spiderScoreColor(axis.avg)
                if (isSelected) {
                    drawCircle(
                        color = nodeColor,
                        radius = 12f,
                        center = pt,
                        style = Stroke(width = 3f)
                    )
                }
                drawCircle(color = Color.White, radius = 8f, center = pt)
                drawCircle(color = nodeColor, radius = 5.5f, center = pt)
            } else {
                drawCircle(color = webColor, radius = 4.5f, center = pt)
            }
        }
    }
}
