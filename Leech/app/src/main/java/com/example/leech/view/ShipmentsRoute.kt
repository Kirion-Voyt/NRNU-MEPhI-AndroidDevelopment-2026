package com.example.leech.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.example.leech.R
import com.example.leech.model.canEdit
import kotlinx.serialization.Serializable

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.leech.model.Shipment
import com.example.leech.model.demoShipments
import com.example.leech.ui.theme.LeechTheme
import com.example.leech.viewmodel.ShipmentsViewModel
import com.example.leech.viewmodel.ShipmentsScreenUiState

@Serializable data object ShipmentList : NavKey
@Serializable private data class Detail(val number: String) : NavKey
@Serializable private data class Edit(val number: String? = null) : NavKey
@Serializable private data object SharedDetail : NavKey

@Composable
fun SharedDetailRoute(shipment: Shipment?, onBack: () -> Unit) {
    // The incoming link is already saved by MainActivity.
    NavDisplay(
        backStack = listOf<NavKey>(SharedDetail),
        onBack = onBack,
        entryProvider = entryProvider {
            entry<SharedDetail> { ShipmentDetailsScreen(shipment, onBack) }
        }
    )
}

@Composable
fun ShipmentsRoute(
    viewModel: ShipmentsViewModel,
    stack: MutableList<NavKey>,
    listState: LazyListState,
    onShare: (Shipment) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current = stack.last()
    val selected = (stack.lastOrNull { it is Detail } as? Detail)?.number
    val items = (state.list as? ShipmentsUiState.Content)?.shipments.orEmpty()
    val snackbarHost = remember { SnackbarHostState() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    fun back() {
        if (stack.size <= 1) return
        if (stack.removeAt(stack.lastIndex) is Edit) viewModel.closeEditor()
    }

    fun open(number: String) {
        if (stack.last() is Detail) stack.removeAt(stack.lastIndex)
        stack.add(Detail(number))
    }

    fun edit(number: String) {
        if (stack.last() != Detail(number)) open(number)
        viewModel.edit(number)
        stack.add(Edit(number))
    }

    state.message?.let { message ->
        val text = stringResource(message.text)
        LaunchedEffect(message.id, text, lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                snackbarHost.showSnackbar(text)
                viewModel.messageShown(message.id)
            }
        }
    }

    val list: @Composable () -> Unit = {
        ShipmentsScreen(
            uiState = state,
            listState = listState,
            selectedNumber = selected,
            editing = current is Edit,
            onRetry = viewModel::load,
            onOpenShipment = ::open,
            onCreateShipment = {
                viewModel.create()
                stack.add(Edit())
            },
            onEditShipment = ::edit,
            onDeleteShipment = viewModel::requestDelete,
            onCancelDelete = viewModel::cancelDelete,
            onConfirmDelete = {
                if (state.pendingDelete == selected && current is Detail) back()
                viewModel.confirmDelete()
            },
            onMenuSelect = viewModel::menuUnavailable,
            snackbarHost = snackbarHost
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp || (maxWidth > maxHeight && maxWidth >= 600.dp)
        Row(Modifier.fillMaxSize()) {
            if (wide) {
                Box(Modifier.weight(0.45f)) { list() }
                VerticalDivider()
            }
            NavDisplay(
                modifier = Modifier.weight(if (wide) 0.55f else 1f).fillMaxHeight(),
                backStack = stack,
                onBack = ::back,
                entryProvider = entryProvider {
                    entry<ShipmentList> {
                        if (!wide) list()
                        else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (items.isNotEmpty()) Text(stringResource(R.string.shipment_select))
                        }
                    }
                    entry<Detail> { key ->
                        val item = items.find { it.number == key.number }
                        if (item == null) {
                            MissingShipment(state.list, ::back, viewModel::load)
                        } else {
                            ShipmentDetailsScreen(
                                shipment = item,
                                onBack = ::back,
                                onShare = { onShare(item) },
                                onEdit = if (item.canEdit) ({ edit(item.number) }) else null
                            )
                        }
                    }
                    entry<Edit> { key ->
                        val editor = state.editor
                        if (editor == null || (key.number != null && editor.target != key.number)) {
                            MissingShipment(state.list, ::back, viewModel::load)
                        } else {
                            ShipmentEditorScreen(
                                draft = editor.draft,
                                editing = editor.editing,
                                onDraftChange = viewModel::changeDraft,
                                onBack = ::back,
                                onSave = {
                                    viewModel.save()
                                    if (viewModel.state.value.editor == null) back()
                                }
                            )
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun MissingShipment(list: ShipmentsUiState, onBack: () -> Unit, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (list) {
            ShipmentsUiState.Loading -> CircularProgressIndicator()
            ShipmentsUiState.Error -> {
                Text(stringResource(R.string.shipments_load_error))
                Button(onClick = onRetry) { Text(stringResource(R.string.shipments_retry)) }
            }
            else -> Text(stringResource(R.string.shipment_missing))
        }
        TextButton(onClick = onBack) { Text(stringResource(R.string.shipment_back)) }
    }
}

@Preview
@Composable
private fun ContentPreview() = LeechTheme { ShipmentsScreen(ShipmentsScreenUiState(list = ShipmentsUiState.Content(demoShipments))) }

@Preview
@Composable
private fun EmptyPreview() = LeechTheme { ShipmentsScreen(ShipmentsScreenUiState(list = ShipmentsUiState.Empty)) }

@Preview
@Composable
private fun ErrorPreview() = LeechTheme { ShipmentsScreen(ShipmentsScreenUiState(list = ShipmentsUiState.Error)) }
