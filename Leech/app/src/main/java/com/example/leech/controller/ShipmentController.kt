package com.example.leech.controller

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.leech.model.Shipment
import com.example.leech.model.ShipmentDraft
import com.example.leech.model.ShipmentStore
import com.example.leech.model.canDelete
import com.example.leech.model.canEdit

class ShipmentController(
    private val store: ShipmentStore,
    selectedNumber: String?,
    editingNumber: String?
) {
    var shipments by mutableStateOf(store.load())
        private set

    private var nextNumber = store.nextNumber(shipments)

    var selected by mutableStateOf(selectedNumber?.let(::find))
        private set

    var editor by mutableStateOf(editingNumber?.takeIf { it == NEW || find(it)?.canEdit == true })
        private set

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
