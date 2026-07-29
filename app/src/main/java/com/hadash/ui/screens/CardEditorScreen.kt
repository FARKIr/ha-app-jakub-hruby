package com.hadash.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hadash.data.model.AccentPresets
import com.hadash.data.model.ButtonCard
import com.hadash.data.model.CameraCard
import com.hadash.data.model.CardConfig
import com.hadash.data.model.CardStyle
import com.hadash.data.model.CardType
import com.hadash.data.model.ChartCard
import com.hadash.data.model.ChartType
import com.hadash.data.model.ClimateCard
import com.hadash.data.model.CoverCard
import com.hadash.data.model.EntityCard
import com.hadash.data.model.GaugeCard
import com.hadash.data.model.GaugeSegment
import com.hadash.data.model.GaugeStyle
import com.hadash.data.model.GlanceCard
import com.hadash.data.model.HaEntity
import com.hadash.data.model.HeaderCard
import com.hadash.data.model.IconSizeOption
import com.hadash.data.model.LightCard
import com.hadash.data.model.LockMode
import com.hadash.data.model.MediaCard
import com.hadash.data.model.SliderCard
import com.hadash.data.model.StatCard
import com.hadash.data.model.TapAction
import com.hadash.data.model.TextAlignOption
import com.hadash.data.model.TextCard
import com.hadash.data.model.ToggleCard
import com.hadash.data.model.WeatherCard
import com.hadash.ui.AppViewModel
import com.hadash.ui.cards.DashboardCardView
import com.hadash.ui.components.AppBackground
import com.hadash.ui.components.ChipSetting
import com.hadash.ui.components.ColorSetting
import com.hadash.ui.components.DropdownSetting
import com.hadash.ui.components.IconPickerDialog
import com.hadash.ui.components.IntFieldSetting
import com.hadash.ui.components.NumberFieldSetting
import com.hadash.ui.components.OptionalNumberFieldSetting
import com.hadash.ui.components.RangeFieldSetting
import com.hadash.ui.components.SettingRow
import com.hadash.ui.components.SettingsSection
import com.hadash.ui.components.SliderSetting
import com.hadash.ui.components.StepperSetting
import com.hadash.ui.components.SwitchSetting
import com.hadash.ui.theme.ColorMath
import kotlin.math.roundToInt

/** Full editor for a single card, with a live preview on top. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardEditorScreen(
    viewModel: AppViewModel,
    pageId: String,
    cardId: String,
    onDone: () -> Unit,
) {
    val config by viewModel.config.collectAsState()
    val entities by viewModel.entities.collectAsState()
    val page = config.pages.firstOrNull { it.id == pageId }

    val initial = remember(cardId, page?.id) {
        if (cardId.startsWith(NEW_CARD_PREFIX)) {
            val typeName = cardId.removePrefix(NEW_CARD_PREFIX)
            (CardType.entries.firstOrNull { it.name == typeName } ?: CardType.ENTITY).create()
        } else {
            page?.cards?.firstOrNull { it.id == cardId } ?: CardType.ENTITY.create()
        }
    }
    var draft by remember(initial.id) { mutableStateOf(initial) }
    val isNew = cardId.startsWith(NEW_CARD_PREFIX)

    Box(Modifier.fillMaxSize()) {
        AppBackground { }
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    navigationIcon = {
                        IconButton(onClick = onDone) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Zpět")
                        }
                    },
                    title = { Text(if (isNew) "Nová karta · ${draft.typeLabel}" else draft.typeLabel) },
                    actions = {
                        if (!isNew) {
                            IconButton(onClick = {
                                viewModel.deleteCard(pageId, draft.id)
                                onDone()
                            }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Smazat",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        IconButton(onClick = {
                            viewModel.saveCard(pageId, draft)
                            onDone()
                        }) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Uložit",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
            },
        ) { innerPadding ->
            Column(
                Modifier
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    "Náhled",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
                )
                DashboardCardView(
                    card = draft,
                    viewModel = viewModel,
                    entities = entities,
                    onMoreInfo = {},
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(20.dp))

                CommonCardSettings(draft, page?.columns ?: 2) { draft = it }

                when (val current = draft) {
                    is EntityCard -> EntityCardEditor(current, entities) { draft = it }
                    is ToggleCard -> ToggleCardEditor(current, entities) { draft = it }
                    is ButtonCard -> ButtonCardEditor(current, entities) { draft = it }
                    is LightCard -> LightCardEditor(current, entities) { draft = it }
                    is SliderCard -> SliderCardEditor(current, entities) { draft = it }
                    is GaugeCard -> GaugeCardEditor(current, entities) { draft = it }
                    is StatCard -> StatCardEditor(current, entities) { draft = it }
                    is ChartCard -> ChartCardEditor(current, entities) { draft = it }
                    is GlanceCard -> GlanceCardEditor(current, entities) { draft = it }
                    is ClimateCard -> ClimateCardEditor(current, entities) { draft = it }
                    is CoverCard -> CoverCardEditor(current, entities) { draft = it }
                    is MediaCard -> MediaCardEditor(current, entities) { draft = it }
                    is WeatherCard -> WeatherCardEditor(current, entities) { draft = it }
                    is CameraCard -> CameraCardEditor(current, entities) { draft = it }
                    is TextCard -> TextCardEditor(current) { draft = it }
                    is HeaderCard -> HeaderCardEditor(current) { draft = it }
                }

                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

/** Prefix marking a not-yet-saved card in the editor route (`new_ENTITY`). */
const val NEW_CARD_PREFIX = "new_"

// ---------------------------------------------------------------------------
// Shared editor building blocks
// ---------------------------------------------------------------------------

@Composable
private fun CommonCardSettings(card: CardConfig, columns: Int, onChange: (CardConfig) -> Unit) {
    SettingsSection("Karta") {
        Column {
            TextFieldSetting(
                label = "Nadpis (prázdné = bez nadpisu)",
                value = card.title,
                onValueChange = { onChange(card.withCommon(title = it)) },
            )
            StepperSetting(
                title = "Šířka (sloupce)",
                value = card.span.coerceIn(1, 4),
                range = 1..maxOf(columns, 4),
                onValueChange = { onChange(card.withCommon(span = it)) },
            )
            DropdownSetting(
                title = "Styl karty",
                options = listOf<CardStyle?>(null) + CardStyle.entries,
                selected = card.style,
                label = { it?.label ?: "Podle motivu" },
                onSelected = { onChange(card.withCommon(style = it)) },
            )
            SwitchSetting(
                title = "Vlastní barva karty",
                checked = card.accent != null,
                onCheckedChange = { enabled ->
                    onChange(card.withCommon(accent = if (enabled) 0xFF3B82F6 else null))
                },
            )
            if (card.accent != null) {
                ColorSetting(
                    title = "Barva",
                    color = card.accent ?: 0xFF3B82F6,
                    onColorChange = { onChange(card.withCommon(accent = it)) },
                    presets = AccentPresets,
                )
            }
        }
    }
}

@Composable
private fun TextFieldSetting(
    label: String,
    value: String,
    singleLine: Boolean = true,
    supporting: String? = null,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        supportingText = supporting?.let { { Text(it) } },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun EntityField(
    label: String,
    entityId: String,
    entities: Map<String, HaEntity>,
    onPick: (String) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    val entity = entities[entityId]
    SettingRow(
        title = label,
        subtitle = entity?.let { "${it.friendlyName} · $entityId" } ?: entityId.ifBlank { "Nevybráno" },
        onClick = { picking = true },
        trailing = { TextButton(onClick = { picking = true }) { Text("Vybrat") } },
    )
    if (picking) {
        EntityPickerDialog(
            entities = entities,
            initiallySelected = listOfNotNull(entityId.takeIf { it.isNotBlank() }),
            multiSelect = false,
            onDismiss = { picking = false },
            onConfirm = { selected ->
                selected.firstOrNull()?.let(onPick)
                picking = false
            },
        )
    }
}

@Composable
private fun EntityListField(
    label: String,
    entityIds: List<String>,
    entities: Map<String, HaEntity>,
    onPick: (List<String>) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    SettingRow(
        title = label,
        subtitle = if (entityIds.isEmpty()) "Nevybráno" else entityIds.joinToString(", ") {
            entities[it]?.friendlyName ?: it
        },
        onClick = { picking = true },
        trailing = { TextButton(onClick = { picking = true }) { Text("Vybrat") } },
    )
    if (picking) {
        EntityPickerDialog(
            entities = entities,
            initiallySelected = entityIds,
            multiSelect = true,
            onDismiss = { picking = false },
            title = "Vyber entity",
            onConfirm = {
                onPick(it)
                picking = false
            },
        )
    }
}

@Composable
private fun IconField(icon: String?, onPick: (String?) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    SettingRow(
        title = "Ikona",
        subtitle = icon ?: "Podle entity",
        onClick = { picking = true },
        trailing = { TextButton(onClick = { picking = true }) { Text("Změnit") } },
    )
    if (picking) {
        IconPickerDialog(
            selected = icon,
            onDismiss = { picking = false },
            onPick = {
                onPick(it)
                picking = false
            },
        )
    }
}

@Composable
private fun TapActionSettings(
    action: TapAction,
    service: String,
    serviceData: String,
    onActionChange: (TapAction) -> Unit,
    onServiceChange: (String) -> Unit,
    onServiceDataChange: (String) -> Unit,
) {
    DropdownSetting(
        title = "Akce při klepnutí",
        options = TapAction.entries.toList(),
        selected = action,
        label = { it.label },
        onSelected = onActionChange,
    )
    if (action == TapAction.CALL_SERVICE) {
        TextFieldSetting(
            label = "Služba (např. light.turn_on)",
            value = service,
            onValueChange = onServiceChange,
        )
        TextFieldSetting(
            label = "Data služby (JSON)",
            value = serviceData,
            onValueChange = onServiceDataChange,
            singleLine = false,
            supporting = "Např. {\"brightness_pct\": 40}",
        )
    }
}

// ---------------------------------------------------------------------------
// Per-type editors
// ---------------------------------------------------------------------------

@Composable
private fun EntityCardEditor(card: EntityCard, entities: Map<String, HaEntity>, onChange: (EntityCard) -> Unit) {
    SettingsSection("Entita") {
        Column {
            EntityField("Entita", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            IconField(card.icon) { onChange(card.copy(icon = it)) }
            TapActionSettings(
                action = card.tapAction,
                service = card.tapService,
                serviceData = card.tapServiceData,
                onActionChange = { onChange(card.copy(tapAction = it)) },
                onServiceChange = { onChange(card.copy(tapService = it)) },
                onServiceDataChange = { onChange(card.copy(tapServiceData = it)) },
            )
        }
    }
    SettingsSection("Vzhled") {
        Column {
            SwitchSetting("Svislé rozvržení", card.vertical) { onChange(card.copy(vertical = it)) }
            SwitchSetting("Zobrazit název", card.showName) { onChange(card.copy(showName = it)) }
            SwitchSetting("Zobrazit stav", card.showState) { onChange(card.copy(showState = it)) }
            SwitchSetting("Zobrazit jednotku", card.showUnit) { onChange(card.copy(showUnit = it)) }
            SwitchSetting("Zobrazit čas změny", card.showLastChanged) { onChange(card.copy(showLastChanged = it)) }
            ChipSetting(
                title = "Velikost ikony",
                options = IconSizeOption.entries.toList(),
                selected = card.iconSize,
                label = { it.label },
                onSelected = { onChange(card.copy(iconSize = it)) },
            )
            StepperSetting("Desetinná místa", card.decimals, 0..3) { onChange(card.copy(decimals = it)) }
        }
    }
}

@Composable
private fun ToggleCardEditor(card: ToggleCard, entities: Map<String, HaEntity>, onChange: (ToggleCard) -> Unit) {
    SettingsSection("Přepínač") {
        Column {
            EntityField("Entita", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            IconField(card.icon) { onChange(card.copy(icon = it)) }
            SwitchSetting("Zobrazit stav", card.showState) { onChange(card.copy(showState = it)) }
        }
    }
    SettingsSection("Ovládání a zámek") {
        Column {
            SwitchSetting(
                title = "Přepínat jen spínačem",
                checked = card.switchOnly,
                subtitle = if (card.switchOnly) {
                    "Klepnutí na kartu otevře detail – bezpečné při rolování"
                } else {
                    "Přepne se klepnutím kamkoli na kartu"
                },
            ) { onChange(card.copy(switchOnly = it)) }
            LockSetting(card.lock) { onChange(card.copy(lock = it)) }
        }
    }
}

/** Shared lock picker for cards that can trigger something. */
@Composable
private fun LockSetting(lock: LockMode, onChange: (LockMode) -> Unit) {
    DropdownSetting(
        title = "Zámek proti nechtěnému spuštění",
        options = LockMode.entries.toList(),
        selected = lock,
        label = { it.label },
        subtitle = lock.description,
        onSelected = onChange,
    )
    if (lock == LockMode.PIN) {
        SettingRow(
            title = "PIN se nastavuje v Nastavení → Zabezpečení",
            subtitle = "Bez nastaveného PINu se karta jen zeptá na potvrzení",
        )
    }
}

@Composable
private fun ButtonCardEditor(card: ButtonCard, entities: Map<String, HaEntity>, onChange: (ButtonCard) -> Unit) {
    SettingsSection("Tlačítko") {
        Column {
            TextFieldSetting("Popisek", card.label) { onChange(card.copy(label = it)) }
            IconField(card.icon) { onChange(card.copy(icon = it)) }
            EntityField("Cílová entita (volitelné)", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            TextFieldSetting(
                label = "Služba (např. script.turn_on)",
                value = card.service,
                onValueChange = { onChange(card.copy(service = it)) },
                supporting = "Prázdné = přepnout cílovou entitu",
            )
            TextFieldSetting(
                label = "Data služby (JSON)",
                value = card.serviceData,
                onValueChange = { onChange(card.copy(serviceData = it)) },
                singleLine = false,
            )
            LockSetting(card.effectiveLock) { onChange(card.copy(lock = it, confirm = false)) }
            SwitchSetting("Zvýrazněné pozadí", card.filled) { onChange(card.copy(filled = it)) }
            ChipSetting(
                title = "Velikost ikony",
                options = IconSizeOption.entries.toList(),
                selected = card.iconSize,
                label = { it.label },
                onSelected = { onChange(card.copy(iconSize = it)) },
            )
        }
    }
}

@Composable
private fun LightCardEditor(card: LightCard, entities: Map<String, HaEntity>, onChange: (LightCard) -> Unit) {
    SettingsSection("Světlo") {
        Column {
            EntityField("Entita světla", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            SwitchSetting("Posuvník jasu", card.showBrightness) { onChange(card.copy(showBrightness = it)) }
            SwitchSetting("Teplota bílé", card.showColorTemp) { onChange(card.copy(showColorTemp = it)) }
            SwitchSetting("Barevné předvolby", card.showColorPresets) { onChange(card.copy(showColorPresets = it)) }
            SwitchSetting("Obarvit podle světla", card.tintByLightColor) { onChange(card.copy(tintByLightColor = it)) }
        }
    }
}

@Composable
private fun SliderCardEditor(card: SliderCard, entities: Map<String, HaEntity>, onChange: (SliderCard) -> Unit) {
    SettingsSection("Posuvník") {
        Column {
            EntityField("Entita", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            RangeFieldSetting(
                title = "Rozsah",
                min = card.min,
                max = card.max,
                onMinChange = { onChange(card.copy(min = it)) },
                onMaxChange = { onChange(card.copy(max = it)) },
                supporting = "Libovolná čísla; pokud entita hlásí vlastní min/max, mají přednost.",
            )
            NumberFieldSetting(
                title = "Krok",
                value = card.step,
                onValueChange = { onChange(card.copy(step = it)) },
                allowNegative = false,
            )
            TextFieldSetting("Jednotka (volitelné)", card.unit) { onChange(card.copy(unit = it)) }
            SwitchSetting("Zobrazit hodnotu", card.showValue) { onChange(card.copy(showValue = it)) }
        }
    }
}

@Composable
private fun GaugeCardEditor(card: GaugeCard, entities: Map<String, HaEntity>, onChange: (GaugeCard) -> Unit) {
    SettingsSection("Budík") {
        Column {
            EntityField("Entita", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            ChipSetting(
                title = "Tvar",
                options = GaugeStyle.entries.toList(),
                selected = card.gaugeStyle,
                label = { it.label },
                onSelected = { onChange(card.copy(gaugeStyle = it)) },
            )
            RangeFieldSetting(
                title = "Rozsah budíku",
                min = card.min,
                max = card.max,
                onMinChange = { onChange(card.copy(min = it)) },
                onMaxChange = { onChange(card.copy(max = it)) },
                supporting = "Zadej libovolná čísla – např. 0 až 5000 W nebo -20 až 50 °C.",
            )
            SliderSetting("Tloušťka", card.thickness, { onChange(card.copy(thickness = it)) }, 4f..40f)
            StepperSetting("Desetinná místa", card.decimals, 0..3) { onChange(card.copy(decimals = it)) }
            SwitchSetting("Zobrazit jednotku", card.showUnit) { onChange(card.copy(showUnit = it)) }
            SwitchSetting("Barevné zóny", card.useSegments) { onChange(card.copy(useSegments = it)) }
        }
    }
    if (card.useSegments) {
        SettingsSection("Barevné zóny") {
            Column {
                card.segments.forEachIndexed { index, segment ->
                    NumberFieldSetting(
                        title = "Zóna ${index + 1} začíná na",
                        value = segment.from,
                        onValueChange = { value ->
                            onChange(
                                card.copy(
                                    segments = card.segments.replaceAt(index, segment.copy(from = value))
                                )
                            )
                        },
                    )
                    ColorSetting(
                        title = "Barva zóny ${index + 1}",
                        color = segment.color,
                        onColorChange = { color ->
                            onChange(card.copy(segments = card.segments.replaceAt(index, segment.copy(color = color))))
                        },
                        presets = AccentPresets,
                    )
                }
            }
        }
    }
}

private fun <T> List<T>.replaceAt(index: Int, value: T): List<T> =
    mapIndexed { i, item -> if (i == index) value else item }

@Composable
private fun StatCardEditor(card: StatCard, entities: Map<String, HaEntity>, onChange: (StatCard) -> Unit) {
    SettingsSection("Statistika") {
        Column {
            EntityField("Entita", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            IconField(card.icon) { onChange(card.copy(icon = it)) }
            HoursSetting(card.hours) { onChange(card.copy(hours = it)) }
            StepperSetting("Desetinná místa", card.decimals, 0..3) { onChange(card.copy(decimals = it)) }
            TextFieldSetting("Vlastní jednotka", card.unitOverride) { onChange(card.copy(unitOverride = it)) }
            SwitchSetting("Mini graf", card.showSparkline) { onChange(card.copy(showSparkline = it)) }
            SwitchSetting("Trend", card.showTrend) { onChange(card.copy(showTrend = it)) }
            SliderSetting("Velikost hodnoty", card.valueSize, { onChange(card.copy(valueSize = it)) }, 18f..64f)
        }
    }
}

@Composable
private fun ChartCardEditor(card: ChartCard, entities: Map<String, HaEntity>, onChange: (ChartCard) -> Unit) {
    SettingsSection("Data grafu") {
        Column {
            EntityListField("Entity", card.entityIds, entities) { onChange(card.copy(entityIds = it)) }
            HoursSetting(card.hours) { onChange(card.copy(hours = it)) }
            ChipSetting(
                title = "Typ grafu",
                options = ChartType.entries.toList(),
                selected = card.chartType,
                label = { it.label },
                onSelected = { onChange(card.copy(chartType = it)) },
            )
        }
    }
    SettingsSection("Vzhled grafu") {
        Column {
            SwitchSetting("Vyhlazená křivka", card.smooth) { onChange(card.copy(smooth = it)) }
            SwitchSetting("Mřížka", card.showGrid) { onChange(card.copy(showGrid = it)) }
            SwitchSetting("Body měření", card.showPoints) { onChange(card.copy(showPoints = it)) }
            SwitchSetting("Legenda", card.showLegend) { onChange(card.copy(showLegend = it)) }
            SwitchSetting("Popisky os", card.showAxisLabels) { onChange(card.copy(showAxisLabels = it)) }
            SliderSetting("Průhlednost výplně", card.fillOpacity, { onChange(card.copy(fillOpacity = it)) }, 0f..1f)
            SliderSetting("Tloušťka čáry", card.strokeWidth, { onChange(card.copy(strokeWidth = it)) }, 1f..6f)
            IntFieldSetting(
                title = "Výška grafu",
                value = card.height,
                onValueChange = { onChange(card.copy(height = it.coerceIn(80, 900))) },
                minimum = 80,
                suffix = "dp",
            )
            OptionalNumberFieldSetting(
                title = "Spodní hranice osy Y",
                value = card.yMin,
                onValueChange = { onChange(card.copy(yMin = it)) },
            )
            OptionalNumberFieldSetting(
                title = "Horní hranice osy Y",
                value = card.yMax,
                onValueChange = { onChange(card.copy(yMax = it)) },
            )
        }
    }
    if (card.entityIds.isNotEmpty()) {
        SettingsSection("Barvy křivek") {
            Column {
                card.entityIds.forEachIndexed { index, entityId ->
                    val fallback = ColorMath.seriesPalette(0xFF3B82F6.toInt(), card.entityIds.size)
                        .getOrElse(index) { 0xFF3B82F6.toInt() }
                    val currentColor = card.seriesColors.getOrNull(index) ?: (fallback.toLong() and 0xFFFFFFFFL)
                    ColorSetting(
                        title = entities[entityId]?.friendlyName ?: entityId,
                        color = currentColor,
                        onColorChange = { color ->
                            val colors = card.seriesColors.toMutableList()
                            while (colors.size <= index) {
                                val padIndex = colors.size
                                colors.add(
                                    ColorMath.seriesPalette(0xFF3B82F6.toInt(), card.entityIds.size)
                                        .getOrElse(padIndex) { 0xFF3B82F6.toInt() }
                                        .toLong() and 0xFFFFFFFFL
                                )
                            }
                            colors[index] = color
                            onChange(card.copy(seriesColors = colors))
                        },
                        presets = AccentPresets,
                    )
                }
            }
        }
    }
}

@Composable
private fun GlanceCardEditor(card: GlanceCard, entities: Map<String, HaEntity>, onChange: (GlanceCard) -> Unit) {
    SettingsSection("Přehled") {
        Column {
            EntityListField("Entity", card.entityIds, entities) { onChange(card.copy(entityIds = it)) }
            StepperSetting("Sloupce", card.columns, 2..6) { onChange(card.copy(columns = it)) }
            SwitchSetting("Názvy", card.showNames) { onChange(card.copy(showNames = it)) }
            SwitchSetting("Stavy", card.showStates) { onChange(card.copy(showStates = it)) }
            ChipSetting(
                title = "Velikost ikony",
                options = IconSizeOption.entries.toList(),
                selected = card.iconSize,
                label = { it.label },
                onSelected = { onChange(card.copy(iconSize = it)) },
            )
            DropdownSetting(
                title = "Akce při klepnutí",
                options = TapAction.entries.toList(),
                selected = card.tapAction,
                label = { it.label },
                onSelected = { onChange(card.copy(tapAction = it)) },
            )
        }
    }
}

@Composable
private fun ClimateCardEditor(card: ClimateCard, entities: Map<String, HaEntity>, onChange: (ClimateCard) -> Unit) {
    SettingsSection("Termostat") {
        Column {
            EntityField("Entita", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            SwitchSetting("Zobrazit režimy", card.showModes) { onChange(card.copy(showModes = it)) }
            SwitchSetting("Aktuální teplota", card.showCurrent) { onChange(card.copy(showCurrent = it)) }
            SliderSetting("Krok teploty", card.stepOverride, { onChange(card.copy(stepOverride = it)) }, 0.1f..2f)
        }
    }
}

@Composable
private fun CoverCardEditor(card: CoverCard, entities: Map<String, HaEntity>, onChange: (CoverCard) -> Unit) {
    SettingsSection("Žaluzie") {
        Column {
            EntityField("Entita", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            SwitchSetting("Posuvník pozice", card.showPosition) { onChange(card.copy(showPosition = it)) }
        }
    }
}

@Composable
private fun MediaCardEditor(card: MediaCard, entities: Map<String, HaEntity>, onChange: (MediaCard) -> Unit) {
    SettingsSection("Přehrávač") {
        Column {
            EntityField("Entita", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            SwitchSetting("Obal alba", card.showArtwork) { onChange(card.copy(showArtwork = it)) }
            SwitchSetting("Hlasitost", card.showVolume) { onChange(card.copy(showVolume = it)) }
        }
    }
}

@Composable
private fun WeatherCardEditor(card: WeatherCard, entities: Map<String, HaEntity>, onChange: (WeatherCard) -> Unit) {
    SettingsSection("Počasí") {
        Column {
            EntityField("Entita počasí", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            SwitchSetting("Detaily", card.showDetails) { onChange(card.copy(showDetails = it)) }
        }
    }
}

@Composable
private fun CameraCardEditor(card: CameraCard, entities: Map<String, HaEntity>, onChange: (CameraCard) -> Unit) {
    SettingsSection("Kamera") {
        Column {
            EntityField("Entita kamery", card.entityId, entities) { onChange(card.copy(entityId = it)) }
            IntFieldSetting(
                title = "Obnovovat po",
                value = card.refreshSeconds,
                onValueChange = { onChange(card.copy(refreshSeconds = it.coerceIn(0, 3600))) },
                suffix = "s",
                supporting = "0 = neobnovovat",
            )
            IntFieldSetting(
                title = "Výška náhledu",
                value = card.height,
                onValueChange = { onChange(card.copy(height = it.coerceIn(80, 900))) },
                minimum = 80,
                suffix = "dp",
            )
        }
    }
}

@Composable
private fun TextCardEditor(card: TextCard, onChange: (TextCard) -> Unit) {
    SettingsSection("Text") {
        Column {
            TextFieldSetting("Text", card.text, singleLine = false) { onChange(card.copy(text = it)) }
            SliderSetting("Velikost písma", card.textSize, { onChange(card.copy(textSize = it)) }, 10f..32f)
            ChipSetting(
                title = "Zarovnání",
                options = TextAlignOption.entries.toList(),
                selected = card.align,
                label = { it.label },
                onSelected = { onChange(card.copy(align = it)) },
            )
            SwitchSetting("Tučně", card.bold) { onChange(card.copy(bold = it)) }
        }
    }
}

@Composable
private fun HeaderCardEditor(card: HeaderCard, onChange: (HeaderCard) -> Unit) {
    SettingsSection("Nadpis sekce") {
        Column {
            TextFieldSetting("Text", card.text) { onChange(card.copy(text = it)) }
            SliderSetting("Velikost písma", card.textSize, { onChange(card.copy(textSize = it)) }, 14f..40f)
            ChipSetting(
                title = "Zarovnání",
                options = TextAlignOption.entries.toList(),
                selected = card.align,
                label = { it.label },
                onSelected = { onChange(card.copy(align = it)) },
            )
            SwitchSetting("Oddělovací čára", card.showDivider) { onChange(card.copy(showDivider = it)) }
        }
    }
}

@Composable
private fun HoursSetting(hours: Int, onChange: (Int) -> Unit) {
    ChipSetting(
        title = "Časové okno",
        options = listOf(1, 3, 6, 12, 24, 48, 72, 168),
        selected = hours,
        label = { if (it >= 24) "${it / 24} d" else "$it h" },
        onSelected = onChange,
    )
}
