package com.hadash.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.hadash.data.model.CameraCard
import com.hadash.data.model.ClimateCard
import com.hadash.data.model.CoverCard
import com.hadash.data.model.HaEntity
import com.hadash.data.model.LightCard
import com.hadash.data.model.MediaCard
import com.hadash.data.model.SliderCard
import com.hadash.data.model.WeatherCard
import com.hadash.ui.AppViewModel
import com.hadash.ui.components.CardShell
import com.hadash.ui.icons.HaIcons
import com.hadash.ui.theme.LocalThemeConfig
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.math.roundToInt

/** Light control: on/off, brightness, colour temperature and colour presets. */
@Composable
fun LightCardView(
    card: LightCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    onMoreInfo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalThemeConfig.current
    val on = entity?.isOn == true
    val lightColor = if (card.tintByLightColor) entity?.rgbColor() ?: accent else accent
    val brightnessPercent = entity?.attrInt("brightness")?.let { it * 100f / 255f } ?: 0f
    var brightness by remember(entity?.entityId) { mutableStateOf(brightnessPercent) }
    LaunchedEffect(brightnessPercent) { brightness = brightnessPercent }

    CardShell(
        modifier = modifier,
        style = card.style,
        accent = lightColor,
        highlighted = on,
        onLongClick = { if (card.entityId.isNotBlank()) onMoreInfo(card.entityId) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (theme.showIcons) {
                IconBadge(HaIcons.forEntity(entity), on, lightColor, 24)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = card.title.ifBlank { entity?.friendlyName ?: card.entityId.ifBlank { "Světlo" } },
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (on) "${brightness.roundToInt()} %" else formatEntityState(entity),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (on) lightColor else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = on,
                onCheckedChange = { if (card.entityId.isNotBlank()) viewModel.toggle(card.entityId) },
                enabled = entity != null,
            )
        }

        if (on && card.showBrightness) {
            Slider(
                value = brightness,
                onValueChange = { brightness = it },
                onValueChangeFinished = {
                    viewModel.callService(
                        "light", "turn_on", card.entityId,
                        buildJsonObject { put("brightness_pct", JsonPrimitive(brightness.roundToInt())) },
                    )
                },
                valueRange = 1f..100f,
            )
        }

        if (on && card.showColorTemp && entity?.attrInt("color_temp_kelvin") != null) {
            val minKelvin = entity.attrInt("min_color_temp_kelvin")?.toFloat() ?: 2000f
            val maxKelvin = entity.attrInt("max_color_temp_kelvin")?.toFloat() ?: 6500f
            var kelvin by remember(entity.entityId) {
                mutableStateOf(entity.attrInt("color_temp_kelvin")?.toFloat() ?: minKelvin)
            }
            Text(
                "Teplota bílé · ${kelvin.roundToInt()} K",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = kelvin.coerceIn(minKelvin, maxKelvin),
                onValueChange = { kelvin = it },
                onValueChangeFinished = {
                    viewModel.callService(
                        "light", "turn_on", card.entityId,
                        buildJsonObject { put("color_temp_kelvin", JsonPrimitive(kelvin.roundToInt())) },
                    )
                },
                valueRange = minKelvin..maxKelvin,
            )
        }

        if (on && card.showColorPresets) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LIGHT_PRESETS.forEach { (r, g, b) ->
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(r, g, b))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .clickable {
                                viewModel.callService(
                                    "light", "turn_on", card.entityId,
                                    buildJsonObject {
                                        put(
                                            "rgb_color",
                                            JsonArray(listOf(JsonPrimitive(r), JsonPrimitive(g), JsonPrimitive(b))),
                                        )
                                    },
                                )
                            }
                    )
                }
            }
        }
    }
}

private val LIGHT_PRESETS = listOf(
    Triple(255, 244, 214),
    Triple(255, 190, 120),
    Triple(255, 120, 90),
    Triple(120, 200, 255),
    Triple(140, 120, 255),
    Triple(120, 255, 170),
)

/** Generic numeric control for number / input_number / fan / cover / volume. */
@Composable
fun SliderCardView(
    card: SliderCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
) {
    val minimum = entity?.attrDouble("min")?.toFloat() ?: card.min
    val maximum = entity?.attrDouble("max")?.toFloat() ?: card.max
    val range = if (maximum > minimum) minimum..maximum else 0f..100f
    val currentValue = entity?.numeric?.toFloat() ?: minimum
    var value by remember(entity?.entityId) { mutableStateOf(currentValue) }
    LaunchedEffect(currentValue) { value = currentValue }

    CardShell(modifier = modifier, style = card.style, accent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = card.title.ifBlank { entity?.friendlyName ?: card.entityId.ifBlank { "Posuvník" } },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (card.showValue) {
                ValueText(
                    value = formatNumber(value.toDouble(), if (card.step >= 1f) 0 else 1),
                    unit = card.unit.ifBlank { entity?.unit },
                    valueSize = 18f,
                    color = accent,
                )
            }
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = { value = it },
            onValueChangeFinished = { entity?.let { viewModel.setNumericValue(it, value) } },
            valueRange = range,
            steps = stepsFor(range, card.step),
            enabled = entity != null,
        )
    }
}

private fun stepsFor(range: ClosedFloatingPointRange<Float>, step: Float): Int {
    if (step <= 0f) return 0
    val count = ((range.endInclusive - range.start) / step).roundToInt() - 1
    return count.coerceIn(0, 200)
}

/** Thermostat with target temperature stepper and HVAC mode chips. */
@Composable
fun ClimateCardView(
    card: ClimateCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    onMoreInfo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val target = entity?.attrDouble("temperature")
    val current = entity?.attrDouble("current_temperature")
    val step = entity?.attrDouble("target_temp_step")?.toFloat() ?: card.stepOverride
    val modes = entity?.attrStringList("hvac_modes").orEmpty()
    val active = entity?.isOn == true

    fun setTarget(newValue: Double) {
        viewModel.callService(
            "climate", "set_temperature", card.entityId,
            buildJsonObject { put("temperature", JsonPrimitive(newValue)) },
        )
    }

    CardShell(
        modifier = modifier,
        style = card.style,
        accent = accent,
        highlighted = active,
        onLongClick = { if (card.entityId.isNotBlank()) onMoreInfo(card.entityId) },
    ) {
        CardHeader(
            title = card.title.ifBlank { entity?.friendlyName ?: "Termostat" },
            icon = HaIcons.forEntity(entity),
            accent = accent,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { target?.let { setTarget(it - step) } },
                enabled = target != null,
            ) { Text("−", style = MaterialTheme.typography.headlineSmall) }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = target?.let { formatNumber(it, 1) } ?: "—",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                )
                if (card.showCurrent && current != null) {
                    Text(
                        text = "aktuálně ${formatNumber(current, 1)} °C",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            IconButton(
                onClick = { target?.let { setTarget(it + step) } },
                enabled = target != null,
            ) { Text("+", style = MaterialTheme.typography.headlineSmall) }
        }

        if (card.showModes && modes.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                modes.take(4).forEach { mode ->
                    FilterChip(
                        selected = entity?.state == mode,
                        onClick = {
                            viewModel.callService(
                                "climate", "set_hvac_mode", card.entityId,
                                buildJsonObject { put("hvac_mode", JsonPrimitive(mode)) },
                            )
                        },
                        label = { Text(translateState(mode), maxLines = 1) },
                    )
                }
            }
        }
    }
}

@Composable
fun CoverCardView(
    card: CoverCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
) {
    val position = entity?.attrInt("current_position")
    var sliderPosition by remember(entity?.entityId) { mutableStateOf(position?.toFloat() ?: 0f) }
    LaunchedEffect(position) { position?.let { sliderPosition = it.toFloat() } }

    CardShell(modifier = modifier, style = card.style, accent = accent) {
        CardHeader(
            title = card.title.ifBlank { entity?.friendlyName ?: "Žaluzie" },
            icon = HaIcons.forEntity(entity),
            accent = accent,
            trailing = {
                Text(
                    text = position?.let { "$it %" } ?: formatEntityState(entity),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CoverButton(Icons.Rounded.ArrowUpward, accent, Modifier.weight(1f)) {
                viewModel.callService("cover", "open_cover", card.entityId, buildJsonObject { })
            }
            CoverButton(Icons.Rounded.Stop, accent, Modifier.weight(1f)) {
                viewModel.callService("cover", "stop_cover", card.entityId, buildJsonObject { })
            }
            CoverButton(Icons.Rounded.ArrowDownward, accent, Modifier.weight(1f)) {
                viewModel.callService("cover", "close_cover", card.entityId, buildJsonObject { })
            }
        }
        if (card.showPosition && position != null) {
            Slider(
                value = sliderPosition,
                onValueChange = { sliderPosition = it },
                onValueChangeFinished = {
                    viewModel.callService(
                        "cover", "set_cover_position", card.entityId,
                        buildJsonObject { put("position", JsonPrimitive(sliderPosition.roundToInt())) },
                    )
                },
                valueRange = 0f..100f,
            )
        }
    }
}

@Composable
private fun CoverButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = accent)
    }
}

@Composable
fun MediaCardView(
    card: MediaCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
) {
    val playing = entity?.state == "playing"
    val artwork = entity?.let { viewModel.entityPictureUrl(it) }
    val volume = entity?.attrDouble("volume_level")?.toFloat()?.times(100f) ?: 0f
    var volumeState by remember(entity?.entityId) { mutableStateOf(volume) }
    LaunchedEffect(volume) { volumeState = volume }

    CardShell(modifier = modifier, style = card.style, accent = accent, highlighted = playing) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (card.showArtwork && artwork != null) {
                AsyncImage(
                    model = artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = entity?.attrString("media_title")
                        ?: card.title.ifBlank { entity?.friendlyName ?: "Přehrávač" },
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entity?.attrString("media_artist") ?: formatEntityState(entity),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                viewModel.callService("media_player", "media_previous_track", card.entityId, buildJsonObject { })
            }) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Předchozí") }

            FilledIconButton(onClick = {
                viewModel.callService("media_player", "media_play_pause", card.entityId, buildJsonObject { })
            }) {
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Přehrát",
                )
            }

            IconButton(onClick = {
                viewModel.callService("media_player", "media_next_track", card.entityId, buildJsonObject { })
            }) { Icon(Icons.Rounded.SkipNext, contentDescription = "Další") }

            if (card.showVolume) {
                Icon(
                    Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Slider(
                    value = volumeState,
                    onValueChange = { volumeState = it },
                    onValueChangeFinished = {
                        viewModel.callService(
                            "media_player", "volume_set", card.entityId,
                            buildJsonObject { put("volume_level", JsonPrimitive(volumeState / 100f)) },
                        )
                    },
                    valueRange = 0f..100f,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun WeatherCardView(
    card: WeatherCard,
    entity: HaEntity?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    CardShell(modifier = modifier, style = card.style, accent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = HaIcons.weatherIcon(entity?.state.orEmpty()),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(46.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                ValueText(
                    value = entity?.attrDouble("temperature")?.let { formatNumber(it, 1) } ?: "—",
                    unit = entity?.attrString("temperature_unit") ?: "°C",
                    valueSize = 30f,
                    weight = FontWeight.Bold,
                )
                Text(
                    text = translateState(entity?.state.orEmpty()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (card.showDetails) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                WeatherDetail("Vlhkost", entity?.attrDouble("humidity")?.let { "${formatNumber(it, 0)} %" })
                WeatherDetail("Vítr", entity?.attrDouble("wind_speed")?.let { "${formatNumber(it, 0)} km/h" })
                WeatherDetail("Tlak", entity?.attrDouble("pressure")?.let { "${formatNumber(it, 0)} hPa" })
            }
        }
    }
}

@Composable
private fun WeatherDetail(label: String, value: String?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value ?: "—",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun CameraCardView(
    card: CameraCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
) {
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(card.refreshSeconds, card.entityId) {
        while (card.refreshSeconds > 0) {
            delay(card.refreshSeconds.coerceAtLeast(2) * 1000L)
            tick++
        }
    }
    val url = entity?.let { viewModel.entityPictureUrl(it) }

    CardShell(modifier = modifier, style = card.style, accent = accent) {
        if (card.title.isNotBlank()) CardHeader(card.title, accent = accent)
        if (url == null) {
            EmptyCardHint("Kamera nemá dostupný náhled")
        } else {
            AsyncImage(
                model = if (url.contains('?')) "$url&_r=$tick" else "$url?_r=$tick",
                contentDescription = card.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(card.height.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
        }
    }
}

/** RGB attribute of a light, if it publishes one. */
fun HaEntity.rgbColor(): Color? {
    val rgb = attributes["rgb_color"] as? JsonArray ?: return null
    if (rgb.size < 3) return null
    val channels = rgb.mapNotNull { (it as? JsonPrimitive)?.content?.toIntOrNull() }
    if (channels.size < 3) return null
    return Color(channels[0], channels[1], channels[2])
}
