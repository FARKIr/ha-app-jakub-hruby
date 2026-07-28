package com.hadash.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hadash.data.model.HaConnection
import com.hadash.ui.AppViewModel
import com.hadash.ui.components.AppBackground
import com.hadash.ui.components.CardShell
import kotlinx.coroutines.launch

/**
 * First-run screen: IP / port / TLS and a long-lived access token, with a
 * connection test before anything is stored.
 */
@Composable
fun SetupScreen(
    viewModel: AppViewModel,
    onConnected: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val existing by viewModel.connection.collectAsState()
    var host by remember(existing.host) { mutableStateOf(existing.host) }
    var port by remember(existing.port) { mutableStateOf(existing.port.toString()) }
    var useSsl by remember(existing.useSsl) { mutableStateOf(existing.useSsl) }
    var token by remember(existing.token) { mutableStateOf(existing.token) }
    var tokenVisible by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    fun candidate() = HaConnection(
        host = host.trim(),
        port = port.trim().toIntOrNull() ?: 8123,
        useSsl = useSsl,
        token = token.trim(),
    )

    AppBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            Icon(
                Icons.Rounded.Home,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(54.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "HA Dash",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                "Vlastní dashboard pro Home Assistant",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))

            CardShell(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it; result = null },
                    label = { Text("IP adresa nebo doména") },
                    placeholder = { Text("192.168.1.10") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it.filter(Char::isDigit); result = null },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier.width(130.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("HTTPS", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = useSsl, onCheckedChange = { useSsl = it; result = null })
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it; result = null },
                    label = { Text("Long-lived access token") },
                    singleLine = true,
                    visualTransformation = if (tokenVisible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    trailingIcon = {
                        IconButton(onClick = { tokenVisible = !tokenVisible }) {
                            Icon(
                                if (tokenVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Zobrazit token",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Token vytvoříš v Home Assistantu ve svém profilu dole v sekci „Dlouhodobé přístupové tokeny“.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(18.dp))

            result?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        testing = true
                        result = null
                        scope.launch {
                            val outcome = viewModel.testConnection(candidate())
                            success = outcome.isSuccess
                            result = outcome.fold(
                                onSuccess = { "Spojení funguje." },
                                onFailure = { it.message ?: "Spojení selhalo." },
                            )
                            testing = false
                        }
                    },
                    enabled = !testing && host.isNotBlank() && token.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) {
                    if (testing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Otestovat")
                }
                Button(
                    onClick = { viewModel.saveConnection(candidate(), onConnected) },
                    enabled = host.isNotBlank() && token.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) { Text("Uložit") }
            }

            if (onBack != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                    Text("Zpět")
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
