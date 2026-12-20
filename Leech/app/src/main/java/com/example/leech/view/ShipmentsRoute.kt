package com.example.leech.view

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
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

@Composable
fun ShipmentsRoute(viewModel: ShipmentsViewModel, onShare: (Shipment) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val editor = state.editor
    val selected = state.selected
    val snackbarHost = remember { SnackbarHostState() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    BackHandler(enabled = editor != null || selected != null) {
        if (editor != null) viewModel.closeEditor() else viewModel.close()
    }

    when {
        editor != null -> ShipmentEditorScreen(
            draft = editor.draft,
            editing = editor.editing,
            onDraftChange = viewModel::changeDraft,
            onBack = viewModel::closeEditor,
            onSave = viewModel::save
        )
        selected != null -> ShipmentDetailsScreen(
            shipment = selected,
            onBack = viewModel::close,
            onShare = { onShare(selected) }
        )
        else -> {
            state.message?.let { message ->
                val text = stringResource(message.text)
                LaunchedEffect(message.id, text, lifecycle) {
                    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        snackbarHost.showSnackbar(text)
                        viewModel.messageShown(message.id)
                    }
                }
            }
            ShipmentsScreen(
                uiState = state,
                onRetry = viewModel::load,
                onOpenShipment = viewModel::open,
                onCreateShipment = viewModel::create,
                onEditShipment = viewModel::edit,
                onDeleteShipment = viewModel::requestDelete,
                onCancelDelete = viewModel::cancelDelete,
                onConfirmDelete = viewModel::confirmDelete,
                onMenuSelect = viewModel::menuUnavailable,
                snackbarHost = snackbarHost
            )
        }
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
