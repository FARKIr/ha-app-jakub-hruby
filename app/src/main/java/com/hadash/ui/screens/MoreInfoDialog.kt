package com.hadash.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hadash.data.model.ChartType
import com.hadash.data.model.HistorySeries
import com.hadash.ui.AppViewModel
import com.hadash.ui.cards.formatEntityState
import com.hadash.ui.components.HistoryChart
import com.hadash.ui.icons.HaIcons
import com.hadash.ui.theme.ColorMath
import kotlinx.serialization.json.JsonPrimitive

private val HISTORY_WINDOWS = listOf(3, 12, 24, 72, 168)

/** Home Assistant style "more info" sheet: state, history and raw attributes. */
@Composable
fun MoreInfoDialog(
    entityId: String,
    viewModel: AppViewModel,
    onDismiss: () -> Unit,
) {
    val entities by viewModel.entities.collectAsState()
    val entity = entities[entityId]
    var hours by remember { mutableStateOf(24) }
    val accent = MaterialTheme.colorScheme.primary

    val numeric = entity?.numeric != null
    val series by produceState(initialValue = emptyList<HistorySeries>(), entityId, hours) {
        value = viewModel.history(listOf(entityId), hours)
    }
    val chartColors = remember(accent) { ColorMath.seriesPalette(accent.toArgb(), 1).map { Color(it) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Zavřít") } },
        dismissButton = {
            if (entity != null && entity.domain in TOGGLEABLE) {
                Button(onClick = { viewModel.toggle(entityId) }) {
                    Text(if (entity.isOn) "Vypnout" else "Zapnout")
                }
            }
        },
        icon = {
            Icon(
                HaIcons.forEntity(entity),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = entity?.friendlyName ?: entityId,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = formatEntityState(entity, decimals = 2),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
                Text(
                    text = entityId,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (numeric || series.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HISTORY_WINDOWS.forEach { window ->
                            FilterChip(
                                selected = hours == window,
                                onClick = { hours = window },
                                label = { Text(if (window >= 24) "${window / 24} d" else "$window h") },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HistoryChart(
                        series = series,
                        colors = chartColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        type = ChartType.AREA,
                    )
                }

                val attributes = entity?.attributes.orEmpty()
                if (attributes.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Atributy",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(Modifier.heightIn(max = 220.dp)) {
                        attributes.entries.take(30).forEach { (key, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(130.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = (value as? JsonPrimitive)?.content ?: value.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        },
    )
}

private val TOGGLEABLE = setOf(
    "light", "switch", "fan", "input_boolean", "automation", "siren", "humidifier",
    "script", "scene", "cover", "lock", "media_player", "climate", "vacuum",
)
