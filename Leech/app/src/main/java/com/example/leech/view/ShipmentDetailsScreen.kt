package com.example.leech.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.leech.R
import com.example.leech.model.Shipment

@Composable
fun ShipmentDetailsScreen(
    shipment: Shipment?,
    onBack: () -> Unit,
    onShare: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null
) {
    Scaffold { innerPadding ->
        Column(Modifier.padding(innerPadding)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.shipment_back), color = MaterialTheme.colorScheme.onPrimary)
                    }
                    Text(
                        if (shipment == null) {
                            stringResource(R.string.shipments_title)
                        } else {
                            stringResource(R.string.shipment_number, shipment.number)
                        },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (shipment == null) {
                    Text(stringResource(R.string.shared_shipment_missing))
                    return@Column
                }
                if (onShare == null) {
                    Text(stringResource(R.string.shipment_read_only))
                } else {
                    if (onEdit != null) {
                        TextButton(onClick = onEdit) { Text(stringResource(R.string.edit_shipment)) }
                    }
                    TextButton(onClick = onShare) {
                        Text(
                            stringResource(R.string.shipment_share),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                ShipmentCard(shipment)
                DetailSection(stringResource(R.string.shipment_cargo), listOf(shipment.cargo))
                DetailSection(stringResource(R.string.shipment_stages), shipment.stages)
                DetailSection(
                    stringResource(R.string.shipment_documents),
                    shipment.documents.ifEmpty { listOf(stringResource(R.string.shipment_no_documents)) }
                )
                DetailSection(stringResource(R.string.shipment_manager), listOf(shipment.manager))
            }
        }
    }
}

@Composable
private fun DetailSection(title: String, lines: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
