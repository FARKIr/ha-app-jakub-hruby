package com.hadash.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hadash.data.model.AlertCondition
import com.hadash.data.model.AlertRule
import com.hadash.data.model.HaEntity
import com.hadash.ui.AppViewModel
import com.hadash.ui.components.AppBackground
import com.hadash.ui.components.CardShell
import com.hadash.ui.components.ChipSetting
import com.hadash.ui.components.IntFieldSetting
import com.hadash.ui.components.NumberFieldSetting
import com.hadash.ui.components.SettingRow
import com.hadash.ui.components.SettingsSection
import com.hadash.ui.components.SwitchSetting
import com.hadash.ui.icons.HaIcons

/**
 * Threshold watches: "tell me when the freezer goes above -15 °C" and friends.
 *
 * Rules are evaluated by AlertMonitor as states arrive; this screen only
 * manages them and makes sure the notification permission is in place.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val config by viewModel.config.collectAsState()
    val entities by viewModel.entities.collectAsState()
    var editing by remember { mutableStateOf<AlertRule?>(null) }
    var permissionGranted by remember { mutableStateOf(viewModel.canPostNotifications()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (!granted) viewModel.notify("Bez povolení oznámení nedorazí")
    }

    fun requestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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
                    title = { Text("Hlídání a upozornění") },
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { editing = AlertRule() },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Přidat hlídání") },
                )
            },
        ) { innerPadding ->
            Column(
                Modifier
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
            ) {
                if (!permissionGranted) {
                    CardShell(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                HaIcons.alert,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Oznámení nejsou povolená", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Bez povolení se hlídání vyhodnocuje, ale nic ti nepřijde.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { requestPermission() }) { Text("Povolit") }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }

                SettingsSection("Režim hlídání") {
                    Column {
                        SwitchSetting(
                            title = "Hlídat i po zavření aplikace",
                            checked = config.behavior.backgroundMonitoring,
                            subtitle = "Drží spojení s HA na pozadí (trvalé oznámení v liště)",
                        ) { enabled ->
                            if (enabled && !permissionGranted) requestPermission()
                            viewModel.setBackgroundMonitoring(enabled)
                        }
                    }
                }

                if (config.alerts.isEmpty()) {
                    SettingsSection("Hlídání") {
                        SettingRow(
                            title = "Zatím žádné hlídání",
                            subtitle = "Přidej si třeba upozornění na teplotu v mrazáku nebo na vybitou baterii.",
                        )
                    }
                } else {
                    SettingsSection("Hlídání (${config.alerts.size})") {
                        Column {
                            config.alerts.forEach { rule ->
                                SettingRow(
                                    title = rule.displayName,
                                    subtitle = describeRule(rule, entities[rule.entityId]),
                                    onClick = { editing = rule },
                                    trailing = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Switch(
                                                checked = rule.enabled,
                                                onCheckedChange = { enabled ->
                                                    viewModel.saveAlert(rule.copy(enabled = enabled))
                                                },
                                            )
                                            IconButton(onClick = { viewModel.deleteAlert(rule.id) }) {
                                                Icon(
                                                    Icons.Rounded.Delete,
                                                    contentDescription = "Smazat",
                                                    tint = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(90.dp))
            }
        }
    }

    editing?.let { rule ->
        AlertRuleDialog(
            rule = rule,
            entities = entities,
            onDismiss = { editing = null },
            onSave = {
                viewModel.saveAlert(it)
                if (!permissionGranted) requestPermission()
                editing = null
            },
        )
    }
}

/** One-line summary shown under a rule's name. */
fun describeRule(rule: AlertRule, entity: HaEntity?): String {
    val unit = entity?.unit?.let { " $it" }.orEmpty()
    val what = entity?.friendlyName ?: rule.entityId.ifBlank { "bez entity" }
    val condition = when (rule.condition) {
        AlertCondition.ABOVE -> "> ${trimNumber(rule.threshold)}$unit"
        AlertCondition.BELOW -> "< ${trimNumber(rule.threshold)}$unit"
        AlertCondition.OUTSIDE ->
            "mimo ${trimNumber(minOf(rule.threshold, rule.thresholdHigh))}–" +
                "${trimNumber(maxOf(rule.threshold, rule.thresholdHigh))}$unit"
        AlertCondition.EQUALS -> "= „${rule.textValue}“"
        else -> rule.condition.label.lowercase()
    }
    val state = entity?.let { " · teď ${it.state}$unit" }.orEmpty()
    return "$what $condition$state"
}

private fun trimNumber(value: Float): String =
    if (value == value.toLong().toFloat()) value.toLong().toString() else value.toString()

@Composable
private fun AlertRuleDialog(
    rule: AlertRule,
    entities: Map<String, HaEntity>,
    onDismiss: () -> Unit,
    onSave: (AlertRule) -> Unit,
) {
    var draft by remember(rule.id) { mutableStateOf(rule) }
    var picking by remember { mutableStateOf(false) }
    val entity = entities[draft.entityId]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (rule.entityId.isBlank()) "Nové hlídání" else "Upravit hlídání") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SettingRow(
                    title = "Entita",
                    subtitle = entity?.let { "${it.friendlyName} · ${it.state}${it.unit?.let { u -> " $u" } ?: ""}" }
                        ?: draft.entityId.ifBlank { "Nevybráno" },
                    onClick = { picking = true },
                    trailing = { TextButton(onClick = { picking = true }) { Text("Vybrat") } },
                )
                ChipSetting(
                    title = "Podmínka",
                    options = AlertCondition.entries.toList(),
                    selected = draft.condition,
                    label = { it.label },
                    onSelected = { draft = draft.copy(condition = it) },
                )
                if (draft.condition.needsThreshold) {
                    NumberFieldSetting(
                        title = if (draft.condition == AlertCondition.OUTSIDE) "Dolní mez" else "Hranice",
                        value = draft.threshold,
                        onValueChange = { draft = draft.copy(threshold = it) },
                        suffix = entity?.unit,
                    )
                    if (draft.condition == AlertCondition.OUTSIDE) {
                        NumberFieldSetting(
                            title = "Horní mez",
                            value = draft.thresholdHigh,
                            onValueChange = { draft = draft.copy(thresholdHigh = it) },
                            suffix = entity?.unit,
                        )
                    }
                }
                if (draft.condition == AlertCondition.EQUALS) {
                    AlertTextField(
                        label = "Hodnota",
                        value = draft.textValue,
                        onValueChange = { draft = draft.copy(textValue = it) },
                    )
                }
                AlertTextField(
                    label = "Název hlídání (volitelné)",
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                )
                AlertTextField(
                    label = "Vlastní text oznámení (volitelné)",
                    value = draft.customMessage,
                    onValueChange = { draft = draft.copy(customMessage = it) },
                )
                IntFieldSetting(
                    title = "Nejdřív znovu za",
                    value = draft.cooldownMinutes,
                    onValueChange = { draft = draft.copy(cooldownMinutes = it) },
                    suffix = "min",
                    supporting = "Chrání před záplavou oznámení u kolísavých čidel",
                )
                SwitchSetting(
                    title = "Upozornit i na návrat do normálu",
                    checked = draft.notifyOnRecovery,
                ) { draft = draft.copy(notifyOnRecovery = it) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(draft) },
                enabled = draft.entityId.isNotBlank(),
            ) { Text("Uložit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
    )

    if (picking) {
        EntityPickerDialog(
            entities = entities,
            initiallySelected = listOfNotNull(draft.entityId.takeIf { it.isNotBlank() }),
            multiSelect = false,
            onDismiss = { picking = false },
            onConfirm = { selected ->
                selected.firstOrNull()?.let { draft = draft.copy(entityId = it) }
                picking = false
            },
        )
    }
}

@Composable
private fun AlertTextField(label: String, value: String, onValueChange: (String) -> Unit) {
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
