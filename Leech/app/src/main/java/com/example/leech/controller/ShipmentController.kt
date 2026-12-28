package com.example.leech.controller

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.leech.model.Shipment
import com.example.leech.model.ShipmentDraft
import com.example.leech.model.ShipmentStore
import com.example.leech.model.canDelete
import com.example.leech.model.canEdit
import com.example.leech.view.ShipmentsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ShipmentController(
    private val store: ShipmentStore,
    private var pendingSelectedNumber: String?,
    private var pendingEditingNumber: String?
) {
    var uiState by mutableStateOf<ShipmentsUiState>(ShipmentsUiState.Loading)
        private set

    private var shipments: List<Shipment>
        get() = (uiState as? ShipmentsUiState.Content)?.shipments.orEmpty()
        set(items) {
            uiState = if (items.isEmpty()) ShipmentsUiState.Empty else ShipmentsUiState.Content(items)
        }

    private var nextNumber = 1
    private var loading = false

    var selected by mutableStateOf<Shipment?>(null)
        private set

    var editor by mutableStateOf<String?>(null)
        private set

    val selectedNumber: String? get() = selected?.number ?: pendingSelectedNumber
    val editingNumber: String? get() = editor ?: pendingEditingNumber

    suspend fun load() {
        if (loading) return
        loading = true
        uiState = ShipmentsUiState.Loading
        try {
            val (items, next) = withContext(Dispatchers.IO) {
                //check(false) {"Test"}
                val saved = store.load()
                saved to store.nextNumber(saved)
            }
            nextNumber = next
            shipments = items
            selected = pendingSelectedNumber?.let(::find)
            editor = pendingEditingNumber?.takeIf { it == NEW || find(it)?.canEdit == true }
            pendingSelectedNumber = null
            pendingEditingNumber = null
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            uiState = ShipmentsUiState.Error
        } finally {
            loading = false
        }
    }

    val editedShipment: Shipment?
        get() = editor?.let(::find)

    private fun find(number: String) = shipments.find { it.number == number }

    fun open(number: String) {
        selected = find(number)
    }

    fun close() {
        selected = null
    }

    fun create() {
        editor = NEW
    }

    fun edit(number: String) {
        if (find(number)?.canEdit == true) editor = number
    }

    fun closeEditor() {
        editor = null
    }

    fun save(draft: ShipmentDraft, initialStage: String, unassignedManager: String) {
        val target = editor ?: return
        if (!draft.isComplete) return

        if (target == NEW) {
            val shipment = Shipment(
                number = (nextNumber++).toString(),
                route = "",
                arrivalDate = "",
                status = Shipment.NEW,
                cost = null,
                cargo = "",
                stages = listOf(initialStage),
                documents = emptyList(),
                manager = unassignedManager
            )
            shipments = listOf(draft.applyTo(shipment)) + shipments
        } else {
            val original = find(target)?.takeIf { it.canEdit } ?: return
            val updated = draft.applyTo(original)
            shipments = shipments.map { if (it.number == target) updated else it }
            if (selected?.number == target) selected = updated
        }
        store.save(shipments, nextNumber)
        closeEditor()
    }

    fun delete(number: String) {
        if (find(number)?.canDelete != true) return
        shipments = shipments.filterNot { it.number == number }
        if (selected?.number == number) close()
        if (editor == number) closeEditor()
        store.save(shipments, nextNumber)
    }

    private companion object {
        const val NEW = "new"
    }
}
