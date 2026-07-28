package com.hadash.ui.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hadash.data.model.ChartCard
import com.hadash.data.model.GaugeCard
import com.hadash.data.model.GaugeStyle
import com.hadash.data.model.HaEntity
import com.hadash.data.model.HistorySeries
import com.hadash.ui.AppViewModel
import com.hadash.ui.components.CardShell
import com.hadash.ui.components.ChartLegend
import com.hadash.ui.components.GaugeView
import com.hadash.ui.components.HistoryChart
import com.hadash.ui.icons.HaIcons
import com.hadash.ui.theme.ColorMath
import kotlinx.coroutines.delay

private const val CHART_REFRESH_MILLIS = 60_000L

/** History graph for one or more entities. */
@Composable
fun ChartCardView(
    card: ChartCard,
    entities: Map<String, HaEntity>,
    accent: Color,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
) {
    val series by produceState(
        initialValue = emptyList<HistorySeries>(),
        card.entityIds,
        card.hours,
    ) {
        while (card.entityIds.isNotEmpty()) {
            value = viewModel.history(card.entityIds, card.hours)
            delay(CHART_REFRESH_MILLIS)
        }
    }

    val colors = remember(card.seriesColors, accent, series.size) {
        val configured = card.seriesColors.map { Color(it.toInt()) }
        val needed = maxOf(series.size, card.entityIds.size, 1)
        if (configured.size >= needed) {
            configured
        } else {
            configured + ColorMath.seriesPalette(accent.toArgb(), needed - configured.size).map { Color(it) }
        }
    }

    CardShell(modifier = modifier, accent = accent, style = card.style) {
        CardHeader(
            title = card.title.ifBlank { "Historie" },
            icon = HaIcons.byMdiName("mdi:chart-line"),
            accent = accent,
            trailing = {
                Text(
                    text = "${card.hours} h",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )

        if (card.entityIds.isEmpty()) {
            EmptyCardHint("Vyber entity, které se mají vykreslit")
            return@CardShell
        }

        HistoryChart(
            series = series,
            colors = colors,
            modifier = Modifier
                .fillMaxWidth()
                .height(card.height.dp),
            type = card.chartType,
            smooth = card.smooth,
            showGrid = card.showGrid,
            showPoints = card.showPoints,
            showAxisLabels = card.showAxisLabels,
            fillOpacity = card.fillOpacity,
            strokeWidth = card.strokeWidth,
            yMin = card.yMin,
            yMax = card.yMax,
        )

        if (card.showLegend && series.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            ChartLegend(series = series, colors = colors)
        }

        // Current values, so the card is useful even before history loads.
        val currentValues = card.entityIds.mapNotNull { id ->
            entities[id]?.let { it.friendlyName to formatEntityState(it, 1) }
        }
        if (series.isEmpty() && currentValues.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            currentValues.forEach { (name, value) ->
                Text(
                    text = "$name · $value",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Arc / ring / bar gauge with optional coloured thresholds. */
@Composable
fun GaugeCardView(
    card: GaugeCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    onMoreInfo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val value = entity?.numeric?.toFloat()
    val span = (card.max - card.min).takeIf { it > 0f } ?: 1f
    val fraction = ((value ?: card.min) - card.min) / span

    val segments: List<Pair<Float, Color>> = remember(card.segments, card.useSegments, card.min, span) {
        if (!card.useSegments) {
            emptyList()
        } else {
            card.segments.map { segment ->
                ((segment.from - card.min) / span).coerceIn(0f, 1f) to Color(segment.color.toInt())
            }
        }
    }
    val activeColor = if (card.useSegments) {
        segments.filter { fraction >= it.first }.maxByOrNull { it.first }?.second ?: accent
    } else {
        accent
    }

    CardShell(
        modifier = modifier,
        accent = activeColor,
        style = card.style,
        onClick = { if (card.entityId.isNotBlank()) onMoreInfo(card.entityId) },
    ) {
        if (card.title.isNotBlank() || entity != null) {
            CardHeader(
                title = card.title.ifBlank { entity?.friendlyName ?: "Budík" },
                accent = activeColor,
            )
        }

        val gaugeHeight = when (card.gaugeStyle) {
            GaugeStyle.BAR -> 34.dp
            GaugeStyle.SEMI -> 96.dp
            else -> 130.dp
        }

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            GaugeView(
                fraction = fraction,
                color = activeColor,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                style = card.gaugeStyle,
                thickness = card.thickness,
                segmentStops = segments,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gaugeHeight),
            ) {
                if (card.gaugeStyle != GaugeStyle.BAR) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = value?.let { formatNumber(it.toDouble(), card.decimals) } ?: "—",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        if (card.showUnit && !entity?.unit.isNullOrBlank()) {
                            Text(
                                text = entity?.unit.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (card.gaugeStyle == GaugeStyle.BAR) {
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth()) {
                Text(
                    text = buildString {
                        append(value?.let { formatNumber(it.toDouble(), card.decimals) } ?: "—")
                        if (card.showUnit) entity?.unit?.let { append(" $it") }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = activeColor,
                )
            }
        }

        Spacer(Modifier.height(2.dp))
        Box(Modifier.fillMaxWidth()) {
            Text(
                text = "${formatNumber(card.min.toDouble(), 0)} – ${formatNumber(card.max.toDouble(), 0)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
