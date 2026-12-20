package com.example.leech.viewmodel

import android.app.Application
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.leech.R
import com.example.leech.model.Shipment
import com.example.leech.model.ShipmentDraft
import com.example.leech.model.ShipmentStore
import com.example.leech.model.canDelete
import com.example.leech.model.canEdit
import com.example.leech.view.ShipmentsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ShipmentEditorState(val target: String, val draft: ShipmentDraft) {
    val editing: Boolean get() = target != NEW_SHIPMENT
}
data class ShipmentMessage(val id: Long, val text: Int)

data class ShipmentsScreenUiState(
    val list: ShipmentsUiState = ShipmentsUiState.Loading,
    val selected: Shipment? = null,
    val editor: ShipmentEditorState? = null,
    val pendingDelete: String? = null,
    val message: ShipmentMessage? = null
)

class ShipmentsViewModel(
    application: Application,
    private val saved: SavedStateHandle
) : AndroidViewModel(application) {
    private val store = ShipmentStore(application)
    private val _state = MutableStateFlow(ShipmentsScreenUiState())
    val state = _state.asStateFlow()

    private val shipments get() =
        (_state.value.list as? ShipmentsUiState.Content)?.shipments.orEmpty()
    private var nextNumber = 1
    private var loadJob: Job? = null
    private var nextMessageId = 0L

    fun loadIfNeeded() {
        if (_state.value.list == ShipmentsUiState.Loading) load()
    }

    fun load() {
        if (loadJob?.isActive == true) return
        _state.value = _state.value.copy(list = ShipmentsUiState.Loading)
        loadJob = viewModelScope.launch {
            try {
                val (items, next) = withContext(Dispatchers.IO) {
                    val records = store.load()
                    records to store.nextNumber(records)
                }
                nextNumber = next
                publishList(items)
                saved.get<String>("selected")?.let(::open)
                saved.get<Bundle>("draft")?.let { bundle ->
                    val target = bundle.getString("target").orEmpty()
                    if (target == NEW_SHIPMENT || find(target)?.canEdit == true) {
                        changeDraft(target, ShipmentDraft(
                            bundle.getString("route").orEmpty(),
                            bundle.getString("date").orEmpty(),
                            bundle.getString("cargo").orEmpty(),
                            bundle.getString("cost").orEmpty()
                        ))
                    } else closeEditor()
                }
                saved.get<String>("delete")?.let(::requestDelete)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(list = ShipmentsUiState.Error)
            }
        }
    }

    private fun publishList(items: List<Shipment>) {
        val list = if (items.isEmpty()) ShipmentsUiState.Empty else ShipmentsUiState.Content(items.toList())
        _state.value = _state.value.copy(list = list)
    }

    private fun find(number: String) = shipments.find { it.number == number }

    fun open(number: String) {
        val shipment = find(number) ?: return
        saved["selected"] = number
        _state.value = _state.value.copy(selected = shipment)
    }

    fun close() {
        saved.remove<String>("selected")
        _state.value = _state.value.copy(selected = null)
    }

    fun create() = changeDraft(NEW_SHIPMENT, ShipmentDraft("", "", "", ""))

    fun edit(number: String) {
        val item = find(number)?.takeIf { it.canEdit } ?: return
        changeDraft(number, ShipmentDraft(item.route, item.arrivalDate, item.cargo, item.cost.orEmpty()))
    }

    fun changeDraft(draft: ShipmentDraft) {
        val editor = _state.value.editor ?: return
        changeDraft(editor.target, draft)
    }

    private fun changeDraft(target: String, draft: ShipmentDraft) {
        saved["draft"] = Bundle().apply {
            putString("target", target)
            putString("route", draft.route)
            putString("date", draft.arrivalDate)
            putString("cargo", draft.cargo)
            putString("cost", draft.cost)
        }
        _state.value = _state.value.copy(editor = ShipmentEditorState(target, draft))
    }

    fun closeEditor() {
        saved.remove<Bundle>("draft")
        _state.value = _state.value.copy(editor = null)
    }

    fun save() {
        val (target, draft) = _state.value.editor ?: return
        if (!draft.isComplete) return
        val creating = target == NEW_SHIPMENT
        val original = if (creating) {
            val app = getApplication<Application>()
            Shipment(
                number = nextNumber.toString(), route = "", arrivalDate = "",
                status = Shipment.NEW, cost = null, cargo = "",
                stages = listOf(app.getString(R.string.shipment_initial_stage)),
                documents = emptyList(),
                manager = app.getString(R.string.shipment_manager_unassigned)
            )
        } else find(target)?.takeIf { it.canEdit } ?: return
        val updated = draft.applyTo(original)
        val items = if (creating) listOf(updated) + shipments
            else shipments.map { if (it.number == target) updated else it }
        val next = if (creating) nextNumber + 1 else nextNumber
        store.save(items, next)
        nextNumber = next
        publishList(items)
        if (_state.value.selected?.number == target) open(target)
        closeEditor()
    }

    fun requestDelete(number: String) {
        if (find(number)?.canDelete != true) return
        saved["delete"] = number
        _state.value = _state.value.copy(pendingDelete = number)
    }

    fun cancelDelete() {
        saved.remove<String>("delete")
        _state.value = _state.value.copy(pendingDelete = null)
    }

    fun confirmDelete() {
        val number = _state.value.pendingDelete ?: return
        cancelDelete()
        if (find(number)?.canDelete != true) return
        val items = shipments.filterNot { it.number == number }
        store.save(items, nextNumber)
        publishList(items)
        if (_state.value.selected?.number == number) close()
        if (_state.value.editor?.target == number) closeEditor()
    }

    fun menuUnavailable() {
        _state.value = _state.value.copy(
            message = ShipmentMessage(++nextMessageId, R.string.menu_unavailable)
        )
    }

    fun messageShown(id: Long) {
        if (_state.value.message?.id == id) {
            _state.value = _state.value.copy(message = null)
        }
    }

}

private const val NEW_SHIPMENT = "new"
