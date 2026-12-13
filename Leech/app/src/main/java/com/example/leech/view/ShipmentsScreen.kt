package com.example.leech.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.example.leech.R
import com.example.leech.model.canDelete
import com.example.leech.model.canEdit
import com.example.leech.ui.theme.CreateShipmentYellow
import com.example.leech.ui.theme.FieldBackground
import kotlinx.coroutines.launch

@Composable
fun ShipmentsScreen(
    state: ShipmentsUiState,
    onRetry: () -> Unit,
    onOpenShipment: (String) -> Unit,
    onCreateShipment: () -> Unit,
    onEditShipment: (String) -> Unit,
    onDeleteShipment: (String) -> Unit
) {
    var menuNumber by remember { mutableStateOf<String?>(null) }
    var deleteNumber by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val unavailable = stringResource(R.string.menu_unavailable)
    val createShipment = stringResource(R.string.create_shipment)
    val loadingDescription = stringResource(R.string.shipments_loading)

    Scaffold(
        floatingActionButton = {
            if (state is ShipmentsUiState.Loading || state is ShipmentsUiState.Error) return@Scaffold
            FloatingActionButton(
                onClick = onCreateShipment,
                modifier = Modifier.padding(end = 12.dp, bottom = 16.dp)
                    .size(80.64.dp)
                    .semantics { contentDescription = createShipment },
                shape = CircleShape,
                containerColor = CreateShipmentYellow,
                contentColor = FieldBackground
            ) {
                Canvas(Modifier.size(32.dp)) {
                    val arm = size.width / 2 - 1.25.dp.toPx()
                    val stroke = 2.5.dp.toPx()
                    drawLine(
                        color = FieldBackground,
                        start = center - Offset(arm, 0f),
                        end = center + Offset(arm, 0f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = FieldBackground,
                        start = center - Offset(0f, arm),
                        end = center + Offset(0f, arm),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHost) }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Row(
                    modifier = Modifier.padding(start = 24.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.shipments_title),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge
                    )
                    ShipmentsMenu {
                        scope.launch {
                            snackbarHost.currentSnackbarData?.dismiss()
                            snackbarHost.showSnackbar(unavailable)
                        }
                    }
                }
            }
            when (state) {
                ShipmentsUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.semantics { contentDescription = loadingDescription }
                    )
                }
                ShipmentsUiState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.shipments_empty))
                }
                ShipmentsUiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.shipments_load_error))
                        Button(onClick = onRetry) { Text(stringResource(R.string.shipments_retry)) }
                    }
                }
                is ShipmentsUiState.Content -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 128.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.shipments, key = { it.number }) { shipment ->
                            Box {
                                ShipmentCard(
                                    shipment = shipment,
                                    onOpen = { onOpenShipment(shipment.number) },
                                    onActions = if (shipment.canDelete) {
                                        { menuNumber = shipment.number }
                                    } else {
                                        null
                                    }
                                )
                                if (shipment.canDelete) {
                                    DropdownMenu(
                                        expanded = menuNumber == shipment.number,
                                        onDismissRequest = { menuNumber = null }
                                    ) {
                                        if (shipment.canEdit) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.edit_shipment)) },
                                                onClick = {
                                                    menuNumber = null
                                                    onEditShipment(shipment.number)
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.delete_shipment)) },
                                            onClick = {
                                                menuNumber = null
                                                deleteNumber = shipment.number
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    deleteNumber?.let { number ->
        AlertDialog(
            onDismissRequest = { deleteNumber = null },
            title = { Text(stringResource(R.string.delete_shipment_title, number)) },
            confirmButton = {
                TextButton(onClick = {
                    deleteNumber = null
                    onDeleteShipment(number)
                }) {
                    Text(stringResource(R.string.delete_shipment_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteNumber = null }) {
                    Text(stringResource(R.string.cancel_action))
                }
            }
        )
    }
}

@Composable
private fun ShipmentsMenu(onSelect: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val menuLabel = stringResource(R.string.shipments_menu)
    val iconColor = MaterialTheme.colorScheme.onPrimary
    val items = listOf(
        R.string.menu_profile,
        R.string.menu_settings,
        R.string.menu_notifications,
        R.string.menu_support
    )

    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics { contentDescription = menuLabel }
        ) {
            Canvas(Modifier.size(24.dp)) {
                for (line in 1..3) {
                    val y = size.height * line / 4
                    drawLine(
                        color = iconColor,
                        start = Offset(3.dp.toPx(), y),
                        end = Offset(size.width - 3.dp.toPx(), y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            properties = PopupProperties(focusable = false),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            items.forEach { label ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        expanded = false
                        onSelect()
                    }
                )
            }
        }
    }
}
