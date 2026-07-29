package com.hadash.ui.screens

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hadash.data.model.AccentPresets
import com.hadash.data.model.AppFont
import com.hadash.data.model.BackgroundStyle
import com.hadash.data.model.CardStyle
import com.hadash.data.model.DarkBackgroundPresets
import com.hadash.data.model.EntityCard
import com.hadash.data.model.GaugeCard
import com.hadash.data.model.LightBackgroundPresets
import com.hadash.data.model.StatCard
import com.hadash.data.model.ThemeMode
import com.hadash.ui.AppViewModel
import com.hadash.ui.cards.DashboardCardView
import com.hadash.ui.components.AppBackground
import com.hadash.ui.components.ChipSetting
import com.hadash.ui.components.ColorSetting
import com.hadash.ui.components.DropdownSetting
import com.hadash.ui.components.SettingsSection
import com.hadash.ui.components.SliderSetting
import com.hadash.ui.components.SettingRow
import com.hadash.ui.components.SwitchSetting
import com.hadash.ui.icons.HaIcons
import com.hadash.ui.theme.LocalIsDark
import kotlin.math.roundToInt

/** Everything about how the dashboard looks, with a live sample row on top. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val config by viewModel.config.collectAsState()
    val entities by viewModel.entities.collectAsState()
    val theme = config.theme
    val dark = LocalIsDark.current
    val context = LocalContext.current

    // OpenDocument (not the photo picker) because only it can hand out a
    // permission that survives a reboot — the wallpaper has to keep working.
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            viewModel.updateTheme {
                it.copy(backgroundImageUri = uri.toString(), backgroundStyle = BackgroundStyle.IMAGE)
            }
        }
    }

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
                        IconButton(onClick = onBack) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Zpět")
                        }
                    },
                    title = { Text("Vzhled") },
                )
            },
        ) { innerPadding ->
            Column(
                Modifier
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
            ) {
                ThemePreview(viewModel, entities.keys.firstOrNull())
                Spacer(Modifier.height(18.dp))

                SettingsSection("Motiv") {
                    Column {
                        ChipSetting(
                            title = "Režim",
                            options = ThemeMode.entries.toList(),
                            selected = theme.mode,
                            label = {
                                when (it) {
                                    ThemeMode.SYSTEM -> "Systém"
                                    ThemeMode.LIGHT -> "Světlý"
                                    ThemeMode.DARK -> "Tmavý"
                                }
                            },
                            onSelected = { mode -> viewModel.updateTheme { it.copy(mode = mode) } },
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            SwitchSetting(
                                title = "Barvy podle tapety (Material You)",
                                checked = theme.useDynamicColor,
                                subtitle = "Přebije vlastní barvy níže",
                            ) { enabled -> viewModel.updateTheme { it.copy(useDynamicColor = enabled) } }
                        }
                    }
                }

                SettingsSection("Barvy") {
                    Column {
                        ColorSetting(
                            title = "Hlavní barva",
                            color = theme.accent,
                            onColorChange = { color -> viewModel.updateTheme { it.copy(accent = color) } },
                            presets = AccentPresets,
                        )
                        ColorSetting(
                            title = "Doplňková barva",
                            color = theme.secondaryAccent,
                            onColorChange = { color -> viewModel.updateTheme { it.copy(secondaryAccent = color) } },
                            presets = AccentPresets,
                        )
                        if (dark) {
                            ColorSetting(
                                title = "Pozadí (tmavý režim)",
                                color = theme.backgroundColor,
                                onColorChange = { color -> viewModel.updateTheme { it.copy(backgroundColor = color) } },
                                presets = DarkBackgroundPresets,
                            )
                        } else {
                            ColorSetting(
                                title = "Pozadí (světlý režim)",
                                color = theme.lightBackgroundColor,
                                onColorChange = { color ->
                                    viewModel.updateTheme { it.copy(lightBackgroundColor = color) }
                                },
                                presets = LightBackgroundPresets,
                            )
                        }
                        SwitchSetting(
                            title = "Vlastní barva karet",
                            checked = theme.cardColor != null,
                        ) { enabled ->
                            viewModel.updateTheme { it.copy(cardColor = if (enabled) 0xFF1B2028 else null) }
                        }
                        theme.cardColor?.let { cardColor ->
                            ColorSetting(
                                title = "Barva karet",
                                color = cardColor,
                                onColorChange = { color -> viewModel.updateTheme { it.copy(cardColor = color) } },
                                presets = DarkBackgroundPresets + LightBackgroundPresets,
                            )
                        }
                        SwitchSetting(
                            title = "Vlastní barva textu",
                            checked = theme.textColor != null,
                        ) { enabled ->
                            viewModel.updateTheme { it.copy(textColor = if (enabled) 0xFFEDF1F7 else null) }
                        }
                        theme.textColor?.let { textColor ->
                            ColorSetting(
                                title = "Barva textu",
                                color = textColor,
                                onColorChange = { color -> viewModel.updateTheme { it.copy(textColor = color) } },
                            )
                        }
                    }
                }

                SettingsSection("Pozadí a karty") {
                    Column {
                        ChipSetting(
                            title = "Styl pozadí",
                            options = BackgroundStyle.entries.toList(),
                            selected = theme.backgroundStyle,
                            label = { it.label },
                            onSelected = { style -> viewModel.updateTheme { it.copy(backgroundStyle = style) } },
                        )
                        if (theme.backgroundStyle == BackgroundStyle.IMAGE) {
                            SettingRow(
                                title = if (theme.backgroundImageUri.isNullOrBlank()) {
                                    "Vybrat fotku z telefonu"
                                } else {
                                    "Změnit fotku"
                                },
                                subtitle = theme.backgroundImageUri?.takeIf { it.isNotBlank() }
                                    ?.substringAfterLast('/')
                                    ?: "Zatím nevybráno",
                                onClick = { pickImage.launch(arrayOf("image/*")) },
                                trailing = {
                                    Icon(
                                        HaIcons.image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                },
                            )
                            SliderSetting(
                                title = "Ztmavení fotky",
                                value = theme.backgroundImageDim,
                                onValueChange = { value ->
                                    viewModel.updateTheme { it.copy(backgroundImageDim = value) }
                                },
                                valueRange = 0f..0.9f,
                                valueLabel = "${(theme.backgroundImageDim * 100).roundToInt()} %",
                            )
                            SliderSetting(
                                title = "Rozostření",
                                value = theme.backgroundImageBlur,
                                onValueChange = { value ->
                                    viewModel.updateTheme { it.copy(backgroundImageBlur = value) }
                                },
                                valueRange = 0f..30f,
                                valueLabel = "${theme.backgroundImageBlur.roundToInt()} dp",
                            )
                            if (!theme.backgroundImageUri.isNullOrBlank()) {
                                SettingRow(
                                    title = "Odebrat fotku",
                                    onClick = {
                                        viewModel.updateTheme { it.copy(backgroundImageUri = null) }
                                    },
                                )
                            }
                        }
                        ChipSetting(
                            title = "Styl karet",
                            options = CardStyle.entries.toList(),
                            selected = theme.cardStyle,
                            label = { it.label },
                            onSelected = { style -> viewModel.updateTheme { it.copy(cardStyle = style) } },
                        )
                        SliderSetting(
                            title = "Zaoblení rohů",
                            value = theme.cornerRadius.toFloat(),
                            onValueChange = { value ->
                                viewModel.updateTheme { it.copy(cornerRadius = value.roundToInt()) }
                            },
                            valueRange = 0f..40f,
                            valueLabel = "${theme.cornerRadius} dp",
                        )
                        SliderSetting(
                            title = "Průhlednost karet",
                            value = theme.cardOpacity,
                            onValueChange = { value -> viewModel.updateTheme { it.copy(cardOpacity = value) } },
                            valueRange = 0.2f..1f,
                            valueLabel = "${(theme.cardOpacity * 100).roundToInt()} %",
                        )
                        SliderSetting(
                            title = "Stín karet",
                            value = theme.cardElevation.toFloat(),
                            onValueChange = { value ->
                                viewModel.updateTheme { it.copy(cardElevation = value.roundToInt()) }
                            },
                            valueRange = 0f..18f,
                            valueLabel = "${theme.cardElevation} dp",
                        )
                        SliderSetting(
                            title = "Tloušťka okraje",
                            value = theme.cardBorderWidth,
                            onValueChange = { value -> viewModel.updateTheme { it.copy(cardBorderWidth = value) } },
                            valueRange = 0f..3f,
                        )
                        SliderSetting(
                            title = "Mezery mezi kartami",
                            value = theme.gridSpacing.toFloat(),
                            onValueChange = { value ->
                                viewModel.updateTheme { it.copy(gridSpacing = value.roundToInt()) }
                            },
                            valueRange = 2f..28f,
                            valueLabel = "${theme.gridSpacing} dp",
                        )
                        SliderSetting(
                            title = "Okraje obrazovky",
                            value = theme.outerPadding.toFloat(),
                            onValueChange = { value ->
                                viewModel.updateTheme { it.copy(outerPadding = value.roundToInt()) }
                            },
                            valueRange = 0f..32f,
                            valueLabel = "${theme.outerPadding} dp",
                        )
                    }
                }

                SettingsSection("Písmo") {
                    Column {
                        DropdownSetting(
                            title = "Rodina písma",
                            options = AppFont.entries.toList(),
                            selected = theme.font,
                            label = { it.label },
                            onSelected = { font -> viewModel.updateTheme { it.copy(font = font) } },
                        )
                        SliderSetting(
                            title = "Velikost písma",
                            value = theme.fontScale,
                            onValueChange = { value -> viewModel.updateTheme { it.copy(fontScale = value) } },
                            valueRange = 0.8f..1.5f,
                            valueLabel = "${(theme.fontScale * 100).roundToInt()} %",
                        )
                        SliderSetting(
                            title = "Prostrkání",
                            value = theme.letterSpacing,
                            onValueChange = { value -> viewModel.updateTheme { it.copy(letterSpacing = value) } },
                            valueRange = -0.5f..2f,
                        )
                        SwitchSetting("Tučné nadpisy", theme.boldTitles) { enabled ->
                            viewModel.updateTheme { it.copy(boldTitles = enabled) }
                        }
                        SwitchSetting("Nadpisy velkými písmeny", theme.uppercaseTitles) { enabled ->
                            viewModel.updateTheme { it.copy(uppercaseTitles = enabled) }
                        }
                    }
                }

                SettingsSection("Ikony a detaily") {
                    Column {
                        SwitchSetting("Zobrazovat ikony", theme.showIcons) { enabled ->
                            viewModel.updateTheme { it.copy(showIcons = enabled) }
                        }
                        SwitchSetting("Barevné ikony", theme.colorfulIcons) { enabled ->
                            viewModel.updateTheme { it.copy(colorfulIcons = enabled) }
                        }
                        SwitchSetting("Animace", theme.animationsEnabled) { enabled ->
                            viewModel.updateTheme { it.copy(animationsEnabled = enabled) }
                        }
                    }
                }

                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

/** Three sample cards so every slider shows its effect immediately. */
@Composable
private fun ThemePreview(viewModel: AppViewModel, sampleEntityId: String?) {
    val entities by viewModel.entities.collectAsState()
    val sample = sampleEntityId ?: entities.keys.firstOrNull() ?: ""
    Column(Modifier.fillMaxWidth()) {
        Text(
            "Náhled",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        DashboardCardView(
            card = EntityCard(title = "Ukázková karta", entityId = sample, vertical = false),
            viewModel = viewModel,
            entities = entities,
            onMoreInfo = {},
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        DashboardCardView(
            card = StatCard(title = "Statistika", entityId = sample, showSparkline = false, showTrend = false),
            viewModel = viewModel,
            entities = entities,
            onMoreInfo = {},
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        DashboardCardView(
            card = GaugeCard(title = "Budík", entityId = sample),
            viewModel = viewModel,
            entities = entities,
            onMoreInfo = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
