package com.example.leech.view

import com.example.leech.model.Shipment

sealed interface ShipmentsUiState {
    data object Loading : ShipmentsUiState
    data object Empty : ShipmentsUiState
    data object Error : ShipmentsUiState
    data class Content(val shipments: List<Shipment>) : ShipmentsUiState
}
