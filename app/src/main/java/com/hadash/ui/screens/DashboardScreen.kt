package com.hadash.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hadash.data.model.CardConfig
import com.hadash.data.model.ConnectionStatus
import com.hadash.data.model.HeaderCard
import com.hadash.ui.AppViewModel
import com.hadash.ui.cards.DashboardCardView
import com.hadash.ui.components.AppBackground
import com.hadash.ui.components.PinDialog
import com.hadash.ui.icons.HaIcons
import com.hadash.ui.theme.LocalThemeConfig
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: AppViewModel,
    onOpenSettings: () -> Unit,
    onEditCard: (pageId: String, cardId: String) -> Unit,
    onAddCard: (pageId: String) -> Unit,
) {
    val config by viewModel.config.collectAsState()
    val entities by viewModel.entities.collectAsState()
    val status by viewModel.status.collectAsState()
    val statusDetail by viewModel.statusDetail.collectAsState()
    val editMode by viewModel.editMode.collectAsState()
    val message by viewModel.message.collectAsState()
    val theme = LocalThemeConfig.current

    var selectedPageIndex by rememberSaveable { mutableStateOf(0) }
    var moreInfoEntityId by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<CardConfig?>(null) }
    var askEditPin by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val pageIndex = selectedPageIndex.coerceIn(0, (config.pages.size - 1).coerceAtLeast(0))
    val page = config.pages.getOrNull(pageIndex)

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AppBackground { }
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    title = {
                        Column {
                            Text(
                                text = page?.name ?: "HA Dash",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ConnectionLine(status, statusDetail)
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.refresh() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Obnovit")
                        }
                        IconButton(onClick = {
                            // Leaving edit mode is always free; entering it can
                            // be protected so a guest cannot rearrange anything.
                            when {
                                editMode -> viewModel.setEditMode(false)
                                config.security.lockEditMode && config.security.pin.isNotBlank() ->
                                    askEditPin = true
                                else -> viewModel.setEditMode(true)
                            }
                        }) {
                            Icon(
                                if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = "Upravit dashboard",
                                tint = if (editMode) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Nastavení")
                        }
                    },
                )
            },
            floatingActionButton = {
                if (editMode && page != null) {
                    ExtendedFloatingActionButton(
                        onClick = { onAddCard(page.id) },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Přidat kartu") },
                    )
                }
            },
        ) { innerPadding ->
            Column(Modifier.padding(innerPadding).fillMaxSize()) {
                if (config.pages.size > 1) {
                    ScrollableTabRow(
                        selectedTabIndex = pageIndex,
                        containerColor = Color.Transparent,
                        edgePadding = 12.dp,
                        divider = {},
                    ) {
                        config.pages.forEachIndexed { index, dashboardPage ->
                            Tab(
                                selected = index == pageIndex,
                                onClick = { selectedPageIndex = index },
                                text = {
                                    Text(
                                        dashboardPage.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                icon = {
                                    HaIcons.byMdiName(dashboardPage.icon)?.let {
                                        Icon(it, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                },
                            )
                        }
                    }
                }

                if (page == null || page.cards.isEmpty()) {
                    EmptyDashboard(editMode) { page?.let { onAddCard(it.id) } }
                } else {
                    val columns = page.columns.coerceIn(1, 4)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(
                            start = theme.outerPadding.dp,
                            end = theme.outerPadding.dp,
                            top = 6.dp,
                            bottom = 96.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(theme.gridSpacing.dp),
                        verticalArrangement = Arrangement.spacedBy(theme.gridSpacing.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = page.cards,
                            key = { it.id },
                            span = { card -> GridItemSpan(min(card.span.coerceAtLeast(1), columns)) },
                        ) { card ->
                            Box {
                                DashboardCardView(
                                    card = card,
                                    viewModel = viewModel,
                                    entities = entities,
                                    onMoreInfo = { moreInfoEntityId = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (editMode && card !is HeaderCard) 0.75f else 1f),
                                )
                                if (editMode) {
                                    EditOverlay(
                                        onEdit = { onEditCard(page.id, card.id) },
                                        onDelete = {
                                            if (config.behavior.confirmCardDeletion) {
                                                pendingDelete = card
                                            } else {
                                                viewModel.deleteCard(page.id, card.id)
                                            }
                                        },
                                        onDuplicate = { viewModel.duplicateCard(page.id, card.id) },
                                        onMoveBack = { viewModel.moveCard(page.id, card.id, -1) },
                                        onMoveForward = { viewModel.moveCard(page.id, card.id, 1) },
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    moreInfoEntityId?.let { entityId ->
        MoreInfoDialog(
            entityId = entityId,
            viewModel = viewModel,
            onDismiss = { moreInfoEntityId = null },
        )
    }

    pendingDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Smazat kartu?") },
            text = {
                Text(
                    "Karta „${card.title.ifBlank { card.typeLabel }}“ zmizí z dashboardu. " +
                        "V Home Assistantu se nic nezmění."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    page?.let { viewModel.deleteCard(it.id, card.id) }
                    pendingDelete = null
                }) { Text("Smazat") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Zrušit") } },
        )
    }

    if (askEditPin) {
        PinDialog(
            expectedPin = config.security.pin,
            title = "Odemkni režim úprav",
            onDismiss = { askEditPin = false },
            onUnlocked = {
                askEditPin = false
                viewModel.setEditMode(true)
            },
        )
    }
}

@Composable
private fun ConnectionLine(status: ConnectionStatus, detail: String?) {
    val (color, label) = when (status) {
        ConnectionStatus.CONNECTED -> MaterialTheme.colorScheme.primary to "Připojeno"
        ConnectionStatus.CONNECTING -> MaterialTheme.colorScheme.tertiary to "Připojuji…"
        ConnectionStatus.AUTH_FAILED -> MaterialTheme.colorScheme.error to "Neplatný token"
        ConnectionStatus.ERROR -> MaterialTheme.colorScheme.error to (detail ?: "Chyba spojení")
        ConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant to "Odpojeno"
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EditOverlay(
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveBack: () -> Unit,
    onMoveForward: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MiniAction(Icons.Rounded.ArrowBack, "Posunout zpět", onMoveBack)
        MiniAction(Icons.Rounded.Edit, "Upravit", onEdit)
        MiniAction(HaIcons.duplicate, "Duplikovat", onDuplicate)
        MiniAction(Icons.Rounded.Delete, "Smazat", onDelete, MaterialTheme.colorScheme.error)
        MiniAction(Icons.Rounded.ArrowForward, "Posunout vpřed", onMoveForward)
    }
}

@Composable
private fun MiniAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(30.dp)) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun EmptyDashboard(editMode: Boolean, onAdd: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            HaIcons.byMdiName("mdi:view-grid") ?: HaIcons.fallback,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            "Zatím tu nic není",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (editMode) "Klepni na „Přidat kartu“ a vyber si entity."
            else "Zapni režim úprav (ikona tužky) a přidej si první kartu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (editMode) {
            Spacer(Modifier.height(18.dp))
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Přidat kartu") },
            )
        }
    }
}
