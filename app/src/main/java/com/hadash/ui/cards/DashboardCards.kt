package com.hadash.ui.cards

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hadash.data.model.ButtonCard
import com.hadash.data.model.CameraCard
import com.hadash.data.model.CardConfig
import com.hadash.data.model.ChartCard
import com.hadash.data.model.ClimateCard
import com.hadash.data.model.CoverCard
import com.hadash.data.model.EntityCard
import com.hadash.data.model.GaugeCard
import com.hadash.data.model.GlanceCard
import com.hadash.data.model.HaEntity
import com.hadash.data.model.HeaderCard
import com.hadash.data.model.HistorySeries
import com.hadash.data.model.LightCard
import com.hadash.data.model.LockMode
import com.hadash.data.model.MediaCard
import com.hadash.data.model.SliderCard
import com.hadash.data.model.StatCard
import com.hadash.data.model.TextAlignOption
import com.hadash.data.model.TextCard
import com.hadash.data.model.ToggleCard
import com.hadash.data.model.WeatherCard
import com.hadash.ui.AppViewModel
import com.hadash.ui.components.CardShell
import com.hadash.ui.components.GuardedAction
import com.hadash.ui.components.Sparkline
import com.hadash.ui.components.rememberGuardedAction
import com.hadash.ui.icons.HaIcons
import com.hadash.ui.theme.LocalBehaviorConfig
import com.hadash.ui.theme.LocalSecurityConfig
import com.hadash.ui.theme.LocalThemeConfig
import com.hadash.ui.theme.toColor

/** Renders any configured card. */
@Composable
fun DashboardCardView(
    card: CardConfig,
    viewModel: AppViewModel,
    entities: Map<String, HaEntity>,
    onMoreInfo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = card.accent?.toColor() ?: MaterialTheme.colorScheme.primary
    when (card) {
        is EntityCard -> EntityCardView(card, entities[card.entityId], accent, viewModel, onMoreInfo, modifier)
        is ToggleCard -> ToggleCardView(card, entities[card.entityId], accent, viewModel, onMoreInfo, modifier)
        is ButtonCard -> ButtonCardView(card, entities[card.entityId], accent, viewModel, modifier)
        is GlanceCard -> GlanceCardView(card, entities, accent, viewModel, onMoreInfo, modifier)
        is StatCard -> StatCardView(card, entities[card.entityId], accent, viewModel, onMoreInfo, modifier)
        is TextCard -> TextCardView(card, accent, modifier)
        is HeaderCard -> HeaderCardView(card, accent, modifier)
        is ChartCard -> ChartCardView(card, entities, accent, viewModel, modifier)
        is GaugeCard -> GaugeCardView(card, entities[card.entityId], accent, viewModel, onMoreInfo, modifier)
        is LightCard -> LightCardView(card, entities[card.entityId], accent, viewModel, onMoreInfo, modifier)
        is SliderCard -> SliderCardView(card, entities[card.entityId], accent, viewModel, modifier)
        is ClimateCard -> ClimateCardView(card, entities[card.entityId], accent, viewModel, onMoreInfo, modifier)
        is CoverCard -> CoverCardView(card, entities[card.entityId], accent, viewModel, modifier)
        is MediaCard -> MediaCardView(card, entities[card.entityId], accent, viewModel, modifier)
        is WeatherCard -> WeatherCardView(card, entities[card.entityId], accent, modifier)
        is CameraCard -> CameraCardView(card, entities[card.entityId], accent, viewModel, modifier)
    }
}

@Composable
fun EntityCardView(
    card: EntityCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    onMoreInfo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalThemeConfig.current
    val active = entity?.isOn == true
    val icon = HaIcons.forEntity(entity, card.icon)
    val name = card.title.ifBlank { entity?.friendlyName ?: card.entityId.ifBlank { "Nenastaveno" } }

    CardShell(
        modifier = modifier,
        style = card.style,
        accent = accent,
        highlighted = active,
        onClick = {
            viewModel.handleTap(card.tapAction, card.entityId, card.tapService, card.tapServiceData, onMoreInfo)
        },
    ) {
        if (card.vertical) {
            if (theme.showIcons) {
                IconBadge(icon, active, accent, card.iconSize.sizeDp)
                Spacer(Modifier.height(10.dp))
            }
            if (card.showName) {
                Text(
                    name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
            }
            if (card.showState) {
                ValueText(
                    value = formatEntityState(entity, card.decimals, includeUnit = false),
                    unit = if (card.showUnit) entity?.unit else null,
                    valueSize = 21f,
                    color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (card.showLastChanged) {
                relativeTime(entity?.lastChanged)?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (theme.showIcons) {
                    IconBadge(icon, active, accent, card.iconSize.sizeDp)
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    if (card.showName) {
                        Text(
                            name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (card.showLastChanged) {
                        relativeTime(entity?.lastChanged)?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (card.showState) {
                    Spacer(Modifier.width(8.dp))
                    ValueText(
                        value = formatEntityState(entity, card.decimals, includeUnit = false),
                        unit = if (card.showUnit) entity?.unit else null,
                        valueSize = 19f,
                        color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
fun ToggleCardView(
    card: ToggleCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    onMoreInfo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalThemeConfig.current
    val behavior = LocalBehaviorConfig.current
    val security = LocalSecurityConfig.current
    val active = entity?.isOn == true
    val icon = HaIcons.forEntity(entity, card.icon)
    val name = card.title.ifBlank { entity?.friendlyName ?: card.entityId.ifBlank { "Nenastaveno" } }

    val guard = rememberGuardedAction(
        lock = card.lock,
        pin = security.pin,
        actionLabel = name,
        hapticsEnabled = behavior.hapticFeedback,
        onHint = { viewModel.notify(it) },
        onRun = { if (card.entityId.isNotBlank()) viewModel.toggle(card.entityId) },
    )
    val openDetail: () -> Unit = { if (card.entityId.isNotBlank()) onMoreInfo(card.entityId) }

    CardShell(
        modifier = modifier,
        style = card.style,
        accent = accent,
        highlighted = active,
        // With switchOnly the card body never toggles, so scrolling past it or
        // tapping the label can't flip a light or a heater by accident.
        onClick = if (card.switchOnly) openDetail else guard.onTap,
        onLongClick = when {
            card.switchOnly -> null
            guard.onLongPress != null -> guard.onLongPress
            else -> openDetail
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (theme.showIcons) {
                IconBadge(icon, active, accent, 24)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (card.showState) {
                    Text(
                        formatEntityState(entity),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (card.lock != LockMode.NONE) {
                Icon(
                    imageVector = HaIcons.lock,
                    contentDescription = "Zamčeno",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            GuardedSwitch(checked = active, enabled = entity != null, guard = guard)
        }
    }
}

/**
 * Switch that respects a [GuardedAction]: for a long-press lock it becomes a
 * read-only indicator wrapped in a press-and-hold target.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GuardedSwitch(checked: Boolean, enabled: Boolean, guard: GuardedAction) {
    if (guard.requiresLongPress) {
        Box(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .combinedClickable(
                    enabled = enabled,
                    onClick = guard.onTap,
                    onLongClick = guard.onLongPress,
                )
        ) {
            Switch(checked = checked, onCheckedChange = null, enabled = enabled)
        }
    } else {
        Switch(
            checked = checked,
            onCheckedChange = { guard.onTap() },
            enabled = enabled,
        )
    }
}

@Composable
fun ButtonCardView(
    card: ButtonCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
) {
    val theme = LocalThemeConfig.current
    val behavior = LocalBehaviorConfig.current
    val security = LocalSecurityConfig.current
    val icon = HaIcons.byMdiName(card.icon) ?: HaIcons.forEntity(entity)
    val label = card.label.ifBlank { card.title.ifBlank { "Spustit" } }

    val guard = rememberGuardedAction(
        lock = card.effectiveLock,
        pin = security.pin,
        actionLabel = label,
        hapticsEnabled = behavior.hapticFeedback,
        onHint = { viewModel.notify(it) },
        onRun = {
            when {
                card.service.isNotBlank() ->
                    viewModel.callService(card.service, card.entityId.ifBlank { null }, card.serviceData)
                card.entityId.isNotBlank() -> viewModel.toggle(card.entityId)
                else -> viewModel.notify("Tlačítko nemá nastavenou akci")
            }
        },
    )

    CardShell(
        modifier = modifier,
        style = card.style,
        accent = accent,
        highlighted = card.filled,
        onClick = guard.onTap,
        onLongClick = guard.onLongPress,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (theme.showIcons) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (card.filled) accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(card.iconSize.sizeDp.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (card.effectiveLock != LockMode.NONE) {
                    Icon(
                        imageVector = HaIcons.lock,
                        contentDescription = "Zamčeno",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun GlanceCardView(
    card: GlanceCard,
    entities: Map<String, HaEntity>,
    accent: Color,
    viewModel: AppViewModel,
    onMoreInfo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalThemeConfig.current
    CardShell(modifier = modifier, style = card.style, accent = accent) {
        if (card.title.isNotBlank()) CardHeader(card.title, accent = accent)
        if (card.entityIds.isEmpty()) {
            EmptyCardHint("Přidej entity v editoru karty")
            return@CardShell
        }
        val columns = card.columns.coerceIn(1, 6)
        card.entityIds.chunked(columns).forEach { rowIds ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowIds.forEach { entityId ->
                    val entity = entities[entityId]
                    val active = entity?.isOn == true
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.handleTap(card.tapAction, entityId, "", "", onMoreInfo)
                            }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (theme.showIcons) {
                            Icon(
                                imageVector = HaIcons.forEntity(entity),
                                contentDescription = null,
                                tint = when {
                                    !theme.colorfulIcons -> MaterialTheme.colorScheme.onSurface
                                    active -> accent
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(card.iconSize.sizeDp.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        if (card.showNames) {
                            Text(
                                text = entity?.friendlyName ?: entityId.substringAfter('.'),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (card.showStates) {
                            Text(
                                text = formatEntityState(entity, 1),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                repeat(columns - rowIds.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun StatCardView(
    card: StatCard,
    entity: HaEntity?,
    accent: Color,
    viewModel: AppViewModel,
    onMoreInfo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalThemeConfig.current
    val history by produceState(initialValue = emptyList<HistorySeries>(), card.entityId, card.hours, entity?.state) {
        if (card.entityId.isNotBlank() && (card.showSparkline || card.showTrend)) {
            value = viewModel.history(listOf(card.entityId), card.hours)
        }
    }
    val points = history.firstOrNull()?.points.orEmpty()
    val delta = if (points.size >= 2) points.last().value - points.first().value else 0.0

    CardShell(
        modifier = modifier,
        style = card.style,
        accent = accent,
        onClick = { if (card.entityId.isNotBlank()) onMoreInfo(card.entityId) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (theme.showIcons) {
                Icon(
                    imageVector = HaIcons.forEntity(entity, card.icon),
                    contentDescription = null,
                    tint = if (theme.colorfulIcons) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = card.title.ifBlank { entity?.friendlyName ?: card.entityId.ifBlank { "Statistika" } },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        ValueText(
            value = formatEntityState(entity, card.decimals, includeUnit = false),
            unit = card.unitOverride.ifBlank { entity?.unit },
            valueSize = card.valueSize,
            color = MaterialTheme.colorScheme.onSurface,
            weight = FontWeight.Bold,
        )
        if (card.showTrend && points.size >= 2) {
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = HaIcons.trendIcon(delta),
                    contentDescription = null,
                    tint = when {
                        delta > 0 -> Color(0xFF22C55E)
                        delta < 0 -> Color(0xFFEF4444)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "${formatNumber(delta, card.decimals)} za ${card.hours} h",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (card.showSparkline && points.size >= 2) {
            Spacer(Modifier.height(10.dp))
            Sparkline(
                values = points.map { it.value.toFloat() },
                color = accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
            )
        }
    }
}

@Composable
fun TextCardView(card: TextCard, accent: Color, modifier: Modifier = Modifier) {
    val theme = LocalThemeConfig.current
    CardShell(modifier = modifier, style = card.style, accent = accent) {
        if (card.title.isNotBlank()) CardHeader(card.title, accent = accent)
        Text(
            text = card.text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = (card.textSize * theme.fontScale).sp),
            fontWeight = if (card.bold) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = card.align.toTextAlign(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun HeaderCardView(card: HeaderCard, accent: Color, modifier: Modifier = Modifier) {
    val theme = LocalThemeConfig.current
    Column(modifier.padding(top = 6.dp)) {
        Text(
            text = if (theme.uppercaseTitles) card.text.uppercase() else card.text,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = (card.textSize * theme.fontScale).sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = card.align.toTextAlign(),
            modifier = Modifier.fillMaxWidth(),
        )
        if (card.showDivider) {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = accent.copy(alpha = 0.35f), thickness = 2.dp)
        }
    }
}

@Composable
fun EmptyCardHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

fun TextAlignOption.toTextAlign(): TextAlign = when (this) {
    TextAlignOption.START -> TextAlign.Start
    TextAlignOption.CENTER -> TextAlign.Center
    TextAlignOption.END -> TextAlign.End
}
