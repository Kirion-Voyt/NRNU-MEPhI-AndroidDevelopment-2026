package com.example.leech

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.leech.controller.LoginController
import com.example.leech.controller.ShipmentController
import com.example.leech.model.Shipment
import com.example.leech.model.ShipmentSnapshotLink
import com.example.leech.model.ShipmentStore
import com.example.leech.ui.theme.LeechTheme
import com.example.leech.view.LoginScreen
import com.example.leech.view.ShipmentDetailsScreen
import com.example.leech.view.ShipmentEditorScreen
import com.example.leech.view.ShipmentsScreen
import kotlinx.coroutines.delay

import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val OFFLINE_MODE = true

class MainActivity : ComponentActivity() {
    private val offline = BuildConfig.DEBUG && OFFLINE_MODE
    private lateinit var shipments: ShipmentController
    private var sharedView by mutableStateOf<SharedView?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val login = if (offline) null else ViewModelProvider(this)[LoginController::class.java]
        shipments = ShipmentController(
            ShipmentStore(applicationContext),
            savedInstanceState?.getString(SELECTED_SHIPMENT),
            savedInstanceState?.getString(SHIPMENT_EDITOR)
        )
        sharedView = if (savedInstanceState == null) {
            sharedViewFrom(intent)
        } else {
            savedInstanceState.getString(SHARED_SHIPMENT)?.let {
                decodeSharedView(Uri.parse(it))
            }
        }

        enableEdgeToEdge()
        setContent {
            val canOpenShipments = offline || login?.isSignedIn == true
            LaunchedEffect(canOpenShipments) {
                //delay(2_000.milliseconds)
                if (canOpenShipments) shipments.load()
            }
            val selected = shipments.selected
            val shared = sharedView
            BackHandler {
                when {
                    shared != null -> closeSharedShipment()
                    shipments.editor != null -> shipments.closeEditor()
                    selected != null -> shipments.close()
                    login?.busy == true -> Unit
                    login?.isSignedIn == true -> login.logout(::finishAndRemoveTask)
                    else -> finishAndRemoveTask()
                }
            }
            LeechTheme {
                when {
                    shared != null -> ShipmentDetailsScreen(
                        shipment = shared.shipment,
                        onBack = ::closeSharedShipment
                    )
                    canOpenShipments && shipments.editor != null -> ShipmentEditorScreen(
                        shipment = shipments.editedShipment,
                        onBack = shipments::closeEditor,
                        onSave = { draft ->
                            shipments.save(
                                draft,
                                getString(R.string.shipment_initial_stage),
                                getString(R.string.shipment_manager_unassigned)
                            )
                        }
                    )
                    canOpenShipments && selected != null -> ShipmentDetailsScreen(
                        shipment = selected,
                        onBack = shipments::close,
                        onShare = { shareShipment(selected) }
                    )
                    canOpenShipments -> ShipmentsScreen(
                        state = shipments.uiState,
                        onRetry = { lifecycleScope.launch { shipments.load() } },
                        onOpenShipment = shipments::open,
                        onCreateShipment = shipments::create,
                        onEditShipment = shipments::edit,
                        onDeleteShipment = shipments::delete
                    )
                    login != null -> LoginScreen(
                        form = login.form,
                        message = login.message,
                        onLoginChange = login::changeLogin,
                        onPasswordChange = login::changePassword,
                        onSubmit = login::submit,
                        busy = login.busy,
                        onRegister = login::register
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedViewFrom(intent)?.let { sharedView = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(SELECTED_SHIPMENT, shipments.selectedNumber)
        outState.putString(SHIPMENT_EDITOR, shipments.editingNumber)
        outState.putString(SHARED_SHIPMENT, sharedView?.restoreLink)
    }

    private fun closeSharedShipment() {
        sharedView = null
    }

    private fun shareShipment(shipment: Shipment) {
        val link = ShipmentSnapshotLink.encode(shipment)
        if (link == null) {
            Toast.makeText(this, R.string.shipment_share_too_large, Toast.LENGTH_SHORT).show()
            return
        }
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, link.toString())
        }
        startActivity(Intent.createChooser(share, getString(R.string.shipment_share)))
    }

    private fun sharedViewFrom(intent: Intent): SharedView? {
        val uri = intent.data ?: return null
        if (intent.action != Intent.ACTION_VIEW || !ShipmentSnapshotLink.hasSupportedAddress(uri)) {
            return null
        }
        return decodeSharedView(uri)
    }

    private fun decodeSharedView(uri: Uri): SharedView {
        val shipment = ShipmentSnapshotLink.decode(uri)
        return SharedView(shipment, if (shipment == null) "" else uri.toString())
    }

    private data class SharedView(val shipment: Shipment?, val restoreLink: String)
    private companion object {
        const val SELECTED_SHIPMENT = "selected_shipment"
        const val SHIPMENT_EDITOR = "shipment_editor"
        const val SHARED_SHIPMENT = "shared_shipment"
    }
}
