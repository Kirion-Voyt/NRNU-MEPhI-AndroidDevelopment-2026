package com.example.leech.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.leech.R
import com.example.leech.model.Shipment
import com.example.leech.model.ShipmentDraft

@Composable
fun ShipmentEditorScreen(shipment: Shipment?, onBack: () -> Unit, onSave: (ShipmentDraft) -> Unit) {
    var route by rememberSaveable(shipment?.number) { mutableStateOf(shipment?.route.orEmpty()) }
    var date by rememberSaveable(shipment?.number) { mutableStateOf(shipment?.arrivalDate.orEmpty()) }
    var cargo by rememberSaveable(shipment?.number) { mutableStateOf(shipment?.cargo.orEmpty()) }
    var cost by rememberSaveable(shipment?.number) { mutableStateOf(shipment?.cost.orEmpty()) }
    val draft = ShipmentDraft(route, date, cargo, cost)
    val editing = shipment != null
    val shape = RoundedCornerShape(20.dp)

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.shipment_back), color = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                stringResource(if (editing) R.string.edit_shipment else R.string.create_shipment),
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = route,
                onValueChange = { route = it },
                label = { Text(stringResource(R.string.shipment_route_required)) },
                placeholder = { Text(stringResource(R.string.shipment_route_example)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = shape
            )
            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text(stringResource(R.string.shipment_date_required)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = shape
            )
            OutlinedTextField(
                value = cargo,
                onValueChange = { cargo = it },
                label = { Text(stringResource(R.string.shipment_cargo_required)) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 4,
                shape = shape
            )
            OutlinedTextField(
                value = cost,
                onValueChange = { cost = it },
                label = { Text(stringResource(R.string.shipment_cost_optional)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = shape
            )

            Button(
                onClick = { onSave(draft) },
                enabled = draft.isComplete,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(if (editing) R.string.save_shipment else R.string.create_shipment))
            }
        }
    }
}
