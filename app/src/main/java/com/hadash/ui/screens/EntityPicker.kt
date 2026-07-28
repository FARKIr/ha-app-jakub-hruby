package com.hadash.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hadash.data.model.HaEntity
import com.hadash.ui.cards.formatEntityState
import com.hadash.ui.icons.HaIcons

/**
 * Searchable entity chooser with domain filters. Works in single and
 * multi-select mode (charts and glance cards take several entities).
 */
@Composable
fun EntityPickerDialog(
    entities: Map<String, HaEntity>,
    initiallySelected: List<String>,
    multiSelect: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit,
    title: String = "Vyber entitu",
) {
    var query by remember { mutableStateOf("") }
    var domainFilter by remember { mutableStateOf<String?>(null) }
    val selection = remember { initiallySelected.toMutableStateList() }

    val domains = remember(entities) {
        entities.values.map { it.domain }.distinct().sorted()
    }

    val filtered = remember(entities, query, domainFilter) {
        entities.values
            .asSequence()
            .filter { domainFilter == null || it.domain == domainFilter }
            .filter { entity ->
                query.isBlank() ||
                    entity.friendlyName.contains(query, ignoreCase = true) ||
                    entity.entityId.contains(query, ignoreCase = true)
            }
            .sortedBy { it.friendlyName.lowercase() }
            .take(400)
            .toList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(selection.toList()) }) { Text("Potvrdit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Hledat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = domainFilter == null,
                            onClick = { domainFilter = null },
                            label = { Text("Vše") },
                        )
                    }
                    items(domains) { domain ->
                        FilterChip(
                            selected = domainFilter == domain,
                            onClick = { domainFilter = if (domainFilter == domain) null else domain },
                            label = { Text(domain) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                if (entities.isEmpty()) {
                    Text(
                        "Zatím nejsou načtené žádné entity – zkontroluj připojení.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(filtered, key = { it.entityId }) { entity ->
                        val checked = selection.contains(entity.entityId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (multiSelect) {
                                        if (checked) selection.remove(entity.entityId)
                                        else selection.add(entity.entityId)
                                    } else {
                                        selection.clear()
                                        selection.add(entity.entityId)
                                    }
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (multiSelect) {
                                Checkbox(checked = checked, onCheckedChange = null)
                            } else {
                                RadioButton(selected = checked, onClick = null)
                            }
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                HaIcons.forEntity(entity),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entity.friendlyName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    entity.entityId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                formatEntityState(entity, 1),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        },
    )
}
