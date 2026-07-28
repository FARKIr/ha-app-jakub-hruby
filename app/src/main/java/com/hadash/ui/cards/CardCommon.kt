package com.hadash.ui.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hadash.data.model.HaEntity
import com.hadash.ui.theme.LocalThemeConfig
import java.time.Duration
import java.time.Instant
import kotlin.math.abs
import kotlin.math.roundToInt

/** Header used by cards that show a title row. */
@Composable
fun CardHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    trailing: @Composable (() -> Unit)? = null,
) {
    if (title.isBlank() && icon == null && trailing == null) return
    val theme = LocalThemeConfig.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null && theme.showIcons) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (theme.colorfulIcons) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = if (theme.uppercaseTitles) title.uppercase() else title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (theme.boldTitles) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) trailing()
    }
    Spacer(Modifier.height(10.dp))
}

/** Circular icon badge that lights up when its entity is on. */
@Composable
fun IconBadge(
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    sizeDp: Int,
    modifier: Modifier = Modifier,
) {
    val theme = LocalThemeConfig.current
    val boxSize = (sizeDp * 1.55f).dp
    val tint = when {
        !theme.colorfulIcons -> MaterialTheme.colorScheme.onSurface
        active -> accent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .size(boxSize)
            .clip(RoundedCornerShape(boxSize / 2.6f))
            .background(
                if (active) accent.copy(alpha = 0.18f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(sizeDp.dp),
        )
    }
}

/** Value + unit rendered as one line with a smaller unit. */
@Composable
fun ValueText(
    value: String,
    unit: String?,
    modifier: Modifier = Modifier,
    valueSize: Float = 22f,
    color: Color = MaterialTheme.colorScheme.onSurface,
    weight: FontWeight = FontWeight.SemiBold,
) {
    val theme = LocalThemeConfig.current
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = (valueSize * theme.fontScale).sp,
            ),
            fontWeight = weight,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!unit.isNullOrBlank()) {
            Spacer(Modifier.width(3.dp))
            Text(
                text = unit,
                style = MaterialTheme.typography.labelMedium,
                color = color.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
    }
}

/** Human readable entity state, localised for the common domains. */
fun formatEntityState(entity: HaEntity?, decimals: Int = 1, includeUnit: Boolean = true): String {
    if (entity == null) return "—"
    if (entity.isUnavailable) return "Nedostupné"
    val numeric = entity.numeric
    if (numeric != null) {
        val text = formatNumber(numeric, decimals)
        val unit = entity.unit
        return if (includeUnit && !unit.isNullOrBlank()) "$text $unit" else text
    }
    return translateState(entity.state)
}

fun formatNumber(value: Double, decimals: Int): String {
    if (decimals <= 0) return value.roundToInt().toString()
    val text = String.format("%.${decimals}f", value)
    // Trim pointless zeros: 21.50 -> 21.5, 21.00 -> 21
    return if (text.contains('.') || text.contains(',')) {
        text.trimEnd('0').trimEnd('.', ',')
    } else {
        text
    }
}

fun translateState(state: String): String = when (state) {
    "on" -> "Zapnuto"
    "off" -> "Vypnuto"
    "open" -> "Otevřeno"
    "closed" -> "Zavřeno"
    "opening" -> "Otevírá se"
    "closing" -> "Zavírá se"
    "home" -> "Doma"
    "not_home" -> "Pryč"
    "locked" -> "Zamčeno"
    "unlocked" -> "Odemčeno"
    "playing" -> "Přehrává"
    "paused" -> "Pozastaveno"
    "idle" -> "Nečinný"
    "standby" -> "Pohotovost"
    "unavailable", "unknown" -> "Nedostupné"
    "heat" -> "Topení"
    "cool" -> "Chlazení"
    "heat_cool" -> "Auto"
    "dry" -> "Odvlhčování"
    "fan_only" -> "Ventilátor"
    "auto" -> "Automaticky"
    "above_horizon" -> "Nad obzorem"
    "below_horizon" -> "Pod obzorem"
    "cleaning" -> "Uklízí"
    "docked" -> "V doku"
    "returning" -> "Vrací se"
    "charging" -> "Nabíjí"
    "sunny" -> "Slunečno"
    "clear-night" -> "Jasná noc"
    "partlycloudy" -> "Polojasno"
    "cloudy" -> "Zataženo"
    "rainy" -> "Deštivo"
    "pouring" -> "Silný déšť"
    "snowy" -> "Sněžení"
    "fog" -> "Mlha"
    "windy" -> "Větrno"
    "lightning", "lightning-rainy" -> "Bouřky"
    "hail" -> "Krupobití"
    "exposed" -> "Odhaleno"
    else -> state.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

/** "před 5 min" style relative time for the last-changed line. */
fun relativeTime(isoTimestamp: String?): String? {
    val instant = isoTimestamp?.let {
        runCatching { java.time.OffsetDateTime.parse(it).toInstant() }.getOrNull()
    } ?: return null
    val duration = Duration.between(instant, Instant.now())
    val seconds = abs(duration.seconds)
    return when {
        seconds < 60 -> "před chvílí"
        seconds < 3600 -> "před ${seconds / 60} min"
        seconds < 86_400 -> "před ${seconds / 3600} h"
        else -> "před ${seconds / 86_400} dny"
    }
}
