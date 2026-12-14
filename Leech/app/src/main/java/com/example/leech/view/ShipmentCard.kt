package com.example.leech.view

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.leech.R
import com.example.leech.model.Shipment

@Composable
fun ShipmentCard(
    shipment: Shipment,
    onOpen: (() -> Unit)? = null,
    onActions: (() -> Unit)? = null
) {
    val cardModifier = if (onOpen == null) {
        Modifier
    } else {
        Modifier.clip(RoundedCornerShape(20.dp)).combinedClickable(
            onClick = onOpen,
            onLongClick = onActions,
            onLongClickLabel = if (onActions == null) null else stringResource(R.string.shipment_actions)
        )
    }

    Surface(
        modifier = cardModifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.shipment_number, shipment.number))
            Text(shipment.route, style = MaterialTheme.typography.titleMedium)
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text(shipment.status, Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
            Text(stringResource(R.string.shipment_arrival, shipment.arrivalDate))
            shipment.cost?.let { Text(stringResource(R.string.shipment_cost, it)) }
        }
    }
}
