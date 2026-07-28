package com.hadash.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.hadash.data.model.ConnectionStatus
import com.hadash.data.model.DashboardPage
import com.hadash.ui.AppViewModel
import com.hadash.ui.components.AppBackground
import com.hadash.ui.components.SettingRow
import com.hadash.ui.components.SettingsSection
import com.hadash.ui.components.StepperSetting

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenConnection: () -> Unit,
    onDisconnected: () -> Unit,
) {
    val config by viewModel.config.collectAsState()
    val connection by viewModel.connection.collectAsState()
    val status by viewModel.status.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var editingPage by remember { mutableStateOf<DashboardPage?>(null) }
    var showImport by remember { mutableStateOf(false) }
    var confirmForget by remember { mutableStateOf(false) }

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
                    title = { Text("Nastavení") },
                )
            },
        ) { innerPadding ->
            Column(
                Modifier
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
            ) {
                SettingsSection("Připojení") {
                    Column {
                        SettingRow(
                            title = connection.host.ifBlank { "Nenastaveno" },
                            subtitle = "${connection.baseUrl} · ${statusLabel(status)}",
                            onClick = onOpenConnection,
                            trailing = { TextButton(onClick = onOpenConnection) { Text("Změnit") } },
                        )
                        SettingRow(
                            title = "Znovu připojit",
                            subtitle = "Obnoví WebSocket spojení",
                            onClick = { viewModel.reconnect() },
                        )
                        SettingRow(
                            title = "Odpojit a smazat data",
                            subtitle = "Zapomene token i všechny dashboardy",
                            onClick = { confirmForget = true },
                        )
                    }
                }

                SettingsSection("Vzhled") {
                    SettingRow(
                        title = "Vzhled a motiv",
                        subtitle = "Barvy, písmo, styl karet, pozadí",
                        onClick = onOpenAppearance,
                    )
                }

                SettingsSection("Dashboardy") {
                    Column {
                        config.pages.forEachIndexed { index, page ->
                            SettingRow(
                                title = page.name,
                                subtitle = "${page.cards.size} karet · ${page.columns} sloupce",
                                onClick = { editingPage = page },
                                trailing = {
                                    Row {
                                        IconButton(
                                            onClick = { viewModel.movePage(page.id, -1) },
                                            enabled = index > 0,
                                        ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Nahoru") }
                                        IconButton(
                                            onClick = { viewModel.movePage(page.id, 1) },
                                            enabled = index < config.pages.lastIndex,
                                        ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Dolů") }
                                        IconButton(onClick = { editingPage = page }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Upravit")
                                        }
                                    }
                                },
                            )
                        }
                        SettingRow(
                            title = "Přidat dashboard",
                            onClick = { viewModel.addPage("Nový dashboard") },
                            trailing = {
                                IconButton(onClick = { viewModel.addPage("Nový dashboard") }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Přidat")
                                }
                            },
                        )
                    }
                }

                SettingsSection("Záloha konfigurace") {
                    Column {
                        SettingRow(
                            title = "Zkopírovat do schránky",
                            subtitle = "Celé nastavení jako JSON",
                            onClick = {
                                clipboard.setText(AnnotatedString(viewModel.exportConfig()))
                                viewModel.notify("Konfigurace zkopírována")
                            },
                        )
                        SettingRow(
                            title = "Sdílet",
                            subtitle = "Odeslat JSON do jiné aplikace",
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, viewModel.exportConfig())
                                }
                                context.startActivity(Intent.createChooser(intent, "Sdílet konfiguraci"))
                            },
                        )
                        SettingRow(
                            title = "Načíst ze schránky / textu",
                            subtitle = "Nahradí současné dashboardy",
                            onClick = { showImport = true },
                        )
                    }
                }

                SettingsSection("O aplikaci") {
                    Column {
                        SettingRow(title = "HA Dash", subtitle = "Verze 1.0")
                        SettingRow(
                            title = "Entity načtené ze serveru",
                            subtitle = "${viewModel.entities.value.size}",
                        )
                    }
                }

                Spacer(Modifier.height(40.dp))
            }
        }
    }

    editingPage?.let { page ->
        PageEditorDialog(
            page = page,
            canDelete = config.pages.size > 1,
            onDismiss = { editingPage = null },
            onSave = {
                viewModel.updatePage(it)
                editingPage = null
            },
            onDelete = {
                viewModel.deletePage(page.id)
                editingPage = null
            },
        )
    }

    if (showImport) {
        ImportDialog(
            initialText = clipboard.getText()?.text.orEmpty(),
            onDismiss = { showImport = false },
            onImport = {
                viewModel.importConfig(it)
                showImport = false
            },
        )
    }

    if (confirmForget) {
        AlertDialog(
            onDismissRequest = { confirmForget = false },
            title = { Text("Odpojit?") },
            text = { Text("Smaže se uložený token i všechny dashboardy v aplikaci. Data v Home Assistantu zůstanou nedotčená.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmForget = false
                    viewModel.forgetConnection(onDisconnected)
                }) { Text("Odpojit") }
            },
            dismissButton = { TextButton(onClick = { confirmForget = false }) { Text("Zrušit") } },
        )
    }
}

private fun statusLabel(status: ConnectionStatus): String = when (status) {
    ConnectionStatus.CONNECTED -> "připojeno"
    ConnectionStatus.CONNECTING -> "připojuji"
    ConnectionStatus.AUTH_FAILED -> "neplatný token"
    ConnectionStatus.ERROR -> "chyba spojení"
    ConnectionStatus.DISCONNECTED -> "odpojeno"
}

@Composable
private fun PageEditorDialog(
    page: DashboardPage,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (DashboardPage) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember(page.id) { mutableStateOf(page.name) }
    var columns by remember(page.id) { mutableStateOf(page.columns) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dashboard") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Název") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                StepperSetting("Počet sloupců", columns, 1..4) { columns = it }
                if (canDelete) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Smazat dashboard", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(page.copy(name = name.ifBlank { page.name }, columns = columns)) }) {
                Text("Uložit")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
    )
}

@Composable
private fun ImportDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Načíst konfiguraci") },
        text = {
            Column {
                Text(
                    "Vlož JSON s konfigurací. Současné dashboardy se přepíšou.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("JSON") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 300.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onImport(text) }, enabled = text.isNotBlank()) { Text("Načíst") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
    )
}
