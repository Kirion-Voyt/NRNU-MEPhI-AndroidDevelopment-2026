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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.leech.R
import com.example.leech.model.ShipmentDraft

@Composable
fun ShipmentEditorScreen(
    draft: ShipmentDraft,
    editing: Boolean,
    onDraftChange: (ShipmentDraft) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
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
                value = draft.route,
                onValueChange = { onDraftChange(draft.copy(route = it)) },
                label = { Text(stringResource(R.string.shipment_route_required)) },
                placeholder = { Text(stringResource(R.string.shipment_route_example)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = shape
            )
            OutlinedTextField(
                value = draft.arrivalDate,
                onValueChange = { onDraftChange(draft.copy(arrivalDate = it)) },
                label = { Text(stringResource(R.string.shipment_date_required)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = shape
            )
            OutlinedTextField(
                value = draft.cargo,
                onValueChange = { onDraftChange(draft.copy(cargo = it)) },
                label = { Text(stringResource(R.string.shipment_cargo_required)) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 4,
                shape = shape
            )
            OutlinedTextField(
                value = draft.cost,
                onValueChange = { onDraftChange(draft.copy(cost = it)) },
                label = { Text(stringResource(R.string.shipment_cost_optional)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = shape
            )

            Button(
                onClick = onSave,
                enabled = draft.isComplete,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(if (editing) R.string.save_shipment else R.string.create_shipment))
            }
        }
    }
}
