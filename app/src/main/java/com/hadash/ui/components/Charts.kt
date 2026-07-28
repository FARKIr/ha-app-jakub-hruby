package com.hadash.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hadash.data.model.ChartType
import com.hadash.data.model.GaugeStyle
import com.hadash.data.model.HistorySeries
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val MAX_RENDERED_POINTS = 260

/**
 * History chart supporting line / area / step / bar rendering for one or more
 * series, with optional grid, markers, legend and axis labels.
 */
@Composable
fun HistoryChart(
    series: List<HistorySeries>,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    type: ChartType = ChartType.AREA,
    smooth: Boolean = true,
    showGrid: Boolean = true,
    showPoints: Boolean = false,
    showAxisLabels: Boolean = true,
    fillOpacity: Float = 0.28f,
    strokeWidth: Float = 2.5f,
    yMin: Float? = null,
    yMax: Float? = null,
) {
    val nonEmpty = series.filter { it.points.isNotEmpty() }
    if (nonEmpty.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "Žádná data historie",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val dataMin = nonEmpty.minOf { s -> s.points.minOf { it.value } }
    val dataMax = nonEmpty.maxOf { s -> s.points.maxOf { it.value } }
    val low = yMin ?: (dataMin - (dataMax - dataMin) * 0.12f).toFloat()
    val high = yMax ?: (dataMax + (dataMax - dataMin) * 0.12f).toFloat()
    val (rangeLow, rangeHigh) = normalizeRange(low, high)

    val timeStart = nonEmpty.minOf { it.points.first().timestampMillis }
    val timeEnd = nonEmpty.maxOf { it.points.last().timestampMillis }

    Column(modifier) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            Canvas(Modifier.fillMaxSize()) {
                if (showGrid) drawGrid(gridColor)

                nonEmpty.forEachIndexed { index, s ->
                    val color = colors.getOrElse(index) { colors.firstOrNull() ?: Color.Cyan }
                    val points = project(s, timeStart, timeEnd, rangeLow, rangeHigh, size)
                    if (points.isEmpty()) return@forEachIndexed

                    when (type) {
                        ChartType.BAR -> drawBars(points, color, fillOpacity)
                        else -> {
                            val path = buildLinePath(points, smooth && type != ChartType.STEP, type == ChartType.STEP)
                            if (type == ChartType.AREA) {
                                drawAreaFill(path, points, color, fillOpacity)
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(width = strokeWidth.dp.toPx(), cap = StrokeCap.Round),
                            )
                            if (showPoints) {
                                points.forEach { p ->
                                    drawCircle(color, radius = (strokeWidth + 1.2f).dp.toPx() / 2f, center = p)
                                }
                            }
                            // Always mark the most recent sample.
                            points.lastOrNull()?.let { last ->
                                drawCircle(color.copy(alpha = 0.28f), radius = 7.dp.toPx(), center = last)
                                drawCircle(color, radius = 3.dp.toPx(), center = last)
                            }
                        }
                    }
                }
            }

            if (showAxisLabels) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    AxisLabel(formatValue(rangeHigh), labelColor)
                    AxisLabel(formatValue(rangeLow), labelColor)
                }
            }
        }

        if (showAxisLabels) {
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                AxisLabel(formatTime(timeStart, timeEnd - timeStart), labelColor)
                AxisLabel(formatTime((timeStart + timeEnd) / 2, timeEnd - timeStart), labelColor)
                AxisLabel(formatTime(timeEnd, timeEnd - timeStart), labelColor)
            }
        }
    }
}

@Composable
private fun AxisLabel(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Clip,
    )
}

/** Compact legend used by multi-series charts. */
@Composable
fun ChartLegend(
    series: List<HistorySeries>,
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        series.forEachIndexed { index, s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.getOrElse(index) { Color.Cyan })
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = s.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Tiny inline trend line used by the stat card. */
@Composable
fun Sparkline(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    strokeWidth: Float = 2f,
) {
    if (values.size < 2) {
        Box(modifier)
        return
    }
    Canvas(modifier) {
        val minValue = values.min()
        val maxValue = values.max()
        val span = (maxValue - minValue).takeIf { abs(it) > 1e-6f } ?: 1f
        val stepX = size.width / (values.size - 1).toFloat()
        val points = values.mapIndexed { index, value ->
            Offset(
                x = index * stepX,
                y = size.height - ((value - minValue) / span) * size.height * 0.86f - size.height * 0.07f,
            )
        }
        val path = buildLinePath(points, smooth = true, step = false)
        if (filled) {
            val fill = Path().apply {
                addPath(path)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
            drawPath(
                fill,
                Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent)),
                style = Fill,
            )
        }
        drawPath(path, color, style = Stroke(width = strokeWidth.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** Arc / ring / semicircle / bar gauge. */
@Composable
fun GaugeView(
    fraction: Float,
    color: Color,
    trackColor: Color,
    style: GaugeStyle,
    thickness: Float,
    modifier: Modifier = Modifier,
    segmentStops: List<Pair<Float, Color>> = emptyList(),
    content: @Composable () -> Unit = {},
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val strokePx = thickness.dp.toPx()
            when (style) {
                GaugeStyle.BAR -> {
                    val barHeight = strokePx
                    val top = (size.height - barHeight) / 2f
                    drawRoundedBar(0f, size.width, top, barHeight, trackColor)
                    if (segmentStops.isEmpty()) {
                        drawRoundedBar(0f, size.width * clamped, top, barHeight, color)
                    } else {
                        // Ascending order so higher segments paint over lower ones.
                        segmentStops.sortedBy { it.first }.forEach { (stop, segmentColor) ->
                            if (clamped > stop) {
                                drawRoundedBar(
                                    size.width * stop,
                                    size.width * clamped,
                                    top,
                                    barHeight,
                                    segmentColor,
                                )
                            }
                        }
                    }
                }

                else -> {
                    val sweepTotal = when (style) {
                        GaugeStyle.RING -> 360f
                        GaugeStyle.SEMI -> 180f
                        else -> 260f
                    }
                    val startAngle = when (style) {
                        GaugeStyle.RING -> -90f
                        GaugeStyle.SEMI -> 180f
                        else -> 140f
                    }
                    val inset = strokePx / 2f + 2.dp.toPx()
                    val diameter = min(size.width, size.height) - inset * 2f
                    val topLeft = Offset(
                        (size.width - diameter) / 2f,
                        (size.height - diameter) / 2f,
                    )
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = startAngle,
                        sweepAngle = sweepTotal,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                    if (segmentStops.isEmpty()) {
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweepTotal * clamped,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    } else {
                        segmentStops.sortedBy { it.first }.forEach { (stop, segmentColor) ->
                            if (clamped > stop) {
                                drawArc(
                                    color = segmentColor,
                                    startAngle = startAngle + sweepTotal * stop,
                                    sweepAngle = sweepTotal * (clamped - stop),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                )
                            }
                        }
                    }
                }
            }
        }
        content()
    }
}

// ---------------------------------------------------------------------------
// Drawing helpers
// ---------------------------------------------------------------------------

private fun DrawScope.drawRoundedBar(
    startX: Float,
    endX: Float,
    top: Float,
    height: Float,
    color: Color,
) {
    val width = (endX - startX).coerceAtLeast(0f)
    if (width <= 0f) return
    drawRoundRect(
        color = color,
        topLeft = Offset(startX, top),
        size = Size(width, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f, height / 2f),
    )
}

private fun DrawScope.drawGrid(color: Color) {
    val rows = 4
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f)
    for (i in 0..rows) {
        val y = size.height * i / rows
        drawLine(
            color = color,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f,
            pathEffect = if (i == rows) null else dash,
        )
    }
}

private fun DrawScope.drawAreaFill(linePath: Path, points: List<Offset>, color: Color, opacity: Float) {
    val fill = Path().apply {
        addPath(linePath)
        lineTo(points.last().x, size.height)
        lineTo(points.first().x, size.height)
        close()
    }
    drawPath(
        path = fill,
        brush = Brush.verticalGradient(
            listOf(color.copy(alpha = opacity.coerceIn(0f, 1f)), color.copy(alpha = 0f))
        ),
        style = Fill,
    )
}

private fun DrawScope.drawBars(points: List<Offset>, color: Color, opacity: Float) {
    if (points.isEmpty()) return
    val maxBars = 48
    val bucketSize = max(1, points.size / maxBars)
    val buckets = points.chunked(bucketSize).map { chunk ->
        Offset(chunk.map { it.x }.average().toFloat(), chunk.map { it.y }.average().toFloat())
    }
    val barWidth = (size.width / buckets.size) * 0.62f
    buckets.forEach { point ->
        val top = point.y.coerceIn(0f, size.height)
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(color.copy(alpha = 0.95f), color.copy(alpha = opacity.coerceIn(0.05f, 1f)))
            ),
            topLeft = Offset(point.x - barWidth / 2f, top),
            size = Size(barWidth, (size.height - top).coerceAtLeast(1f)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 3f, barWidth / 3f),
        )
    }
}

private fun buildLinePath(points: List<Offset>, smooth: Boolean, step: Boolean): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        val previous = points[i - 1]
        val current = points[i]
        when {
            step -> {
                path.lineTo(current.x, previous.y)
                path.lineTo(current.x, current.y)
            }
            smooth -> {
                val midX = (previous.x + current.x) / 2f
                path.cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
            }
            else -> path.lineTo(current.x, current.y)
        }
    }
    return path
}

/** Maps a series onto canvas coordinates, downsampling long histories. */
private fun project(
    series: HistorySeries,
    timeStart: Long,
    timeEnd: Long,
    rangeLow: Float,
    rangeHigh: Float,
    canvas: Size,
): List<Offset> {
    val points = downsample(series)
    if (points.isEmpty()) return emptyList()
    val timeSpan = (timeEnd - timeStart).coerceAtLeast(1L).toFloat()
    val valueSpan = (rangeHigh - rangeLow).takeIf { abs(it) > 1e-6f } ?: 1f
    return points.map { point ->
        val x = ((point.timestampMillis - timeStart) / timeSpan) * canvas.width
        val y = canvas.height - ((point.value.toFloat() - rangeLow) / valueSpan) * canvas.height
        Offset(x.coerceIn(0f, canvas.width), y.coerceIn(0f, canvas.height))
    }
}

private fun downsample(series: com.hadash.data.model.HistorySeries) =
    if (series.points.size <= MAX_RENDERED_POINTS) {
        series.points
    } else {
        val stride = series.points.size / MAX_RENDERED_POINTS + 1
        series.points.filterIndexed { index, _ -> index % stride == 0 || index == series.points.lastIndex }
    }

/** Keeps flat series from collapsing into a zero-height range. */
private fun normalizeRange(low: Float, high: Float): Pair<Float, Float> {
    if (high - low > 1e-4f) return low to high
    val center = (low + high) / 2f
    val pad = if (abs(center) < 1e-4f) 1f else abs(center) * 0.1f
    return (center - pad) to (center + pad)
}

fun formatValue(value: Float): String = when {
    abs(value) >= 1000f -> value.roundToInt().toString()
    abs(value) >= 100f -> String.format("%.0f", value)
    abs(value) >= 10f -> String.format("%.1f", value)
    else -> String.format("%.2f", value).trimEnd('0').trimEnd('.', ',')
}

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d.M.")

fun formatTime(millis: Long, spanMillis: Long): String {
    val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    return if (spanMillis > 36 * 3600_000L) DATE_FORMAT.format(zoned) else TIME_FORMAT.format(zoned)
}
