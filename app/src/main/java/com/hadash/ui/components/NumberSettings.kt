package com.hadash.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Free-form numeric input.
 *
 * Sliders are nice for tweaking, useless for "0 to whatever" ranges — gauges
 * and sliders on the dashboard can watch anything from a percentage to a power
 * meter in watts, so the bounds have to be typed.
 */
@Composable
fun NumberFieldSetting(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    allowNegative: Boolean = true,
    allowDecimals: Boolean = true,
    suffix: String? = null,
    supporting: String? = null,
) {
    // Keep the raw text so a half-typed "-" or "12." does not get rewritten.
    var text by remember(value) { mutableStateOf(formatNumberInput(value, allowDecimals)) }

    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val cleaned = sanitizeNumberInput(raw, allowNegative, allowDecimals)
            text = cleaned
            cleaned.toFloatOrNull()?.let(onValueChange)
        },
        label = { Text(title) },
        singleLine = true,
        suffix = suffix?.let { { Text(it) } },
        supportingText = supporting?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowDecimals) KeyboardType.Number else KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** Two numeric fields side by side, used for min/max pairs. */
@Composable
fun RangeFieldSetting(
    title: String,
    min: Float,
    max: Float,
    onMinChange: (Float) -> Unit,
    onMaxChange: (Float) -> Unit,
    minLabel: String = "Min",
    maxLabel: String = "Max",
    supporting: String? = null,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberFieldSetting(
                title = minLabel,
                value = min,
                onValueChange = onMinChange,
                modifier = Modifier.weight(1f),
            )
            NumberFieldSetting(
                title = maxLabel,
                value = max,
                onValueChange = onMaxChange,
                modifier = Modifier.weight(1f),
            )
        }
        if (supporting != null) {
            Text(
                supporting,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (max <= min) {
            Text(
                "Maximum musí být větší než minimum.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** Numeric field that also accepts "empty" for automatic behaviour. */
@Composable
fun OptionalNumberFieldSetting(
    title: String,
    value: Float?,
    onValueChange: (Float?) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "auto",
) {
    var text by remember(value) { mutableStateOf(value?.let { formatNumberInput(it, true) } ?: "") }

    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val cleaned = sanitizeNumberInput(raw, allowNegative = true, allowDecimals = true)
            text = cleaned
            onValueChange(if (cleaned.isBlank()) null else cleaned.toFloatOrNull())
        },
        label = { Text(title) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** Integer field for counts such as seconds, heights or cooldowns. */
@Composable
fun IntFieldSetting(
    title: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minimum: Int = 0,
    suffix: String? = null,
    supporting: String? = null,
) {
    NumberFieldSetting(
        title = title,
        value = value.toFloat(),
        onValueChange = { onValueChange(it.roundToInt().coerceAtLeast(minimum)) },
        modifier = modifier,
        allowNegative = minimum < 0,
        allowDecimals = false,
        suffix = suffix,
        supporting = supporting,
    )
}

/** Drops everything that is not part of a number, keeping one sign and one dot. */
internal fun sanitizeNumberInput(raw: String, allowNegative: Boolean, allowDecimals: Boolean): String {
    val normalized = raw.replace(',', '.')
    val negative = allowNegative && normalized.startsWith("-")
    val digitsAndDots = buildString {
        var dotSeen = false
        for (character in normalized) {
            when {
                character.isDigit() -> append(character)
                character == '.' && allowDecimals && !dotSeen -> {
                    dotSeen = true
                    append(character)
                }
            }
        }
    }
    return if (negative) "-$digitsAndDots" else digitsAndDots
}

/** Renders 21.0 as "21" but keeps 21.5 intact. */
internal fun formatNumberInput(value: Float, allowDecimals: Boolean): String = when {
    !allowDecimals -> value.roundToInt().toString()
    value == value.toLong().toFloat() -> value.toLong().toString()
    else -> value.toString()
}
