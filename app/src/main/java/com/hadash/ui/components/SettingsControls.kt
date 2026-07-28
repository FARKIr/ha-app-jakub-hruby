package com.hadash.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hadash.ui.icons.HaIcons
import com.hadash.ui.theme.ColorMath
import kotlin.math.roundToInt

/** Section heading used across the settings screens. */
@Composable
fun SettingsSection(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp, top = 4.dp),
        )
        CardShell(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)) {
            content()
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun SwitchSetting(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingRow(
        title = title,
        subtitle = subtitle,
        onClick = { onCheckedChange(!checked) },
        trailing = { Switch(checked = checked, onCheckedChange = onCheckedChange) },
    )
}

@Composable
fun SliderSetting(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    valueLabel: String = formatValue(value),
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
        )
    }
}

@Composable
fun <T> DropdownSetting(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelected: (T) -> Unit,
    subtitle: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        SettingRow(
            title = title,
            subtitle = subtitle,
            onClick = { expanded = true },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        label(selected),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                    trailingIcon = {
                        if (option == selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null)
                        }
                    },
                )
            }
        }
    }
}

/** Horizontal chip selector — nicer than a dropdown for 2-5 options. */
@Composable
fun <T> ChipSetting(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelected: (T) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelected(option) },
                    label = { Text(label(option)) },
                )
            }
        }
    }
}

@Composable
fun ColorSetting(
    title: String,
    color: Long,
    onColorChange: (Long) -> Unit,
    subtitle: String? = null,
    presets: List<Pair<String, Long>> = emptyList(),
) {
    var showPicker by remember { mutableStateOf(false) }
    SettingRow(
        title = title,
        subtitle = subtitle ?: ColorMath.toHex(color.toInt()),
        onClick = { showPicker = true },
        trailing = {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(color.toInt()))
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
        },
    )
    if (showPicker) {
        ColorPickerDialog(
            initial = color,
            presets = presets,
            onDismiss = { showPicker = false },
            onConfirm = {
                onColorChange(it)
                showPicker = false
            },
        )
    }
}

/** HSL colour picker with presets and a hex field. */
@Composable
fun ColorPickerDialog(
    initial: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
    presets: List<Pair<String, Long>> = emptyList(),
) {
    val initialHsl = remember(initial) { ColorMath.toHsl(initial.toInt()) }
    var hue by remember { mutableStateOf(initialHsl[0]) }
    var saturation by remember { mutableStateOf(initialHsl[1]) }
    var lightness by remember { mutableStateOf(initialHsl[2]) }
    var hexText by remember { mutableStateOf(ColorMath.toHex(initial.toInt())) }

    val current = ColorMath.fromHsl(hue, saturation, lightness)

    fun updateFromHsl() {
        hexText = ColorMath.toHex(ColorMath.fromHsl(hue, saturation, lightness))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(current.toLong() and 0xFFFFFFFFL) }) { Text("Použít") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
        title = { Text("Vyber barvu") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(current))
                )
                Spacer(Modifier.height(14.dp))

                ColorSlider("Odstín", hue / 360f, listOf(
                    Color(0xFFFF0000), Color(0xFFFFFF00), Color(0xFF00FF00),
                    Color(0xFF00FFFF), Color(0xFF0000FF), Color(0xFFFF00FF), Color(0xFFFF0000),
                )) {
                    hue = it * 360f
                    updateFromHsl()
                }
                ColorSlider("Sytost", saturation, listOf(
                    Color(ColorMath.fromHsl(hue, 0f, lightness)),
                    Color(ColorMath.fromHsl(hue, 1f, lightness)),
                )) {
                    saturation = it
                    updateFromHsl()
                }
                ColorSlider("Světlost", lightness, listOf(
                    Color.Black,
                    Color(ColorMath.fromHsl(hue, saturation, 0.5f)),
                    Color.White,
                )) {
                    lightness = it
                    updateFromHsl()
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { text ->
                        hexText = text
                        ColorMath.parseHex(text)?.let { parsed ->
                            val hsl = ColorMath.toHsl(parsed)
                            hue = hsl[0]
                            saturation = hsl[1]
                            lightness = hsl[2]
                        }
                    },
                    label = { Text("Hex") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (presets.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("Přednastavené", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(46.dp),
                        modifier = Modifier.heightIn(max = 190.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(presets) { (_, presetColor) ->
                            val selected = (presetColor.toInt() == current)
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(presetColor.toInt()))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        val hsl = ColorMath.toHsl(presetColor.toInt())
                                        hue = hsl[0]
                                        saturation = hsl[1]
                                        lightness = hsl[2]
                                        updateFromHsl()
                                    }
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun ColorSlider(
    label: String,
    value: Float,
    gradient: List<Color>,
    onValueChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(androidx.compose.ui.graphics.Brush.horizontalGradient(gradient))
            )
            Slider(
                value = value.coerceIn(0f, 1f),
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Grid of the icons the app can render, used when customising a card. */
@Composable
fun IconPickerDialog(
    selected: String?,
    onDismiss: () -> Unit,
    onPick: (String?) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPick(null) }) { Text("Automaticky") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
        title = { Text("Ikona karty") },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(52.dp),
                modifier = Modifier.heightIn(max = 380.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(HaIcons.picker) { (name, vector) ->
                    val isSelected = name == selected
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .clickable { onPick(name) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            vector,
                            contentDescription = name,
                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    )
}

@Composable
fun DividerRow() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
    )
}

/** Small numeric stepper for counts such as columns or span. */
@Composable
fun StepperSetting(
    title: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
) {
    SettingRow(
        title = title,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { if (value > range.first) onValueChange(value - 1) },
                    enabled = value > range.first,
                ) { Text("−", style = MaterialTheme.typography.titleLarge) }
                Text(
                    value.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.width(28.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                TextButton(
                    onClick = { if (value < range.last) onValueChange(value + 1) },
                    enabled = value < range.last,
                ) { Text("+", style = MaterialTheme.typography.titleLarge) }
            }
        },
    )
}

internal fun Float.roundTo(decimals: Int): Float {
    var factor = 1f
    repeat(decimals) { factor *= 10f }
    return (this * factor).roundToInt() / factor
}
