package com.example.leech.model

data class ShipmentDraft(
    val route: String,
    val arrivalDate: String,
    val cargo: String,
    val cost: String
) {
    val isComplete: Boolean
        get() = route.isNotBlank() && arrivalDate.isNotBlank() && cargo.isNotBlank()

    fun applyTo(shipment: Shipment) = shipment.copy(
        route = route.trim(),
        arrivalDate = arrivalDate.trim(),
        cargo = cargo.trim(),
        cost = cost.trim().ifEmpty { null }
    )
}
