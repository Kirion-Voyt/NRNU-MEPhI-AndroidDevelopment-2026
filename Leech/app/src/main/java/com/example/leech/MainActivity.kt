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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.leech.viewmodel.LoginViewModel
import com.example.leech.viewmodel.ShipmentsViewModel
import com.example.leech.model.Shipment
import com.example.leech.model.ShipmentSnapshotLink
import com.example.leech.ui.theme.LeechTheme
import com.example.leech.view.LoginScreen
import com.example.leech.view.ShipmentDetailsScreen
import com.example.leech.view.ShipmentsRoute


class MainActivity : ComponentActivity() {
    private lateinit var login: LoginViewModel
    private lateinit var shipments: ShipmentsViewModel
    private var sharedView by mutableStateOf<SharedView?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        login = ViewModelProvider(this)[LoginViewModel::class.java]
        shipments = ViewModelProvider(this)[ShipmentsViewModel::class.java]
        sharedView = if (savedInstanceState == null) {
            sharedViewFrom(intent)
        } else {
            savedInstanceState.getString(SHARED_SHIPMENT)?.let {
                decodeSharedView(Uri.parse(it))
            }
        }

        enableEdgeToEdge()
        setContent {
            val auth by login.state.collectAsStateWithLifecycle()
            LaunchedEffect(auth.signedIn) {
                if (auth.signedIn) shipments.loadIfNeeded()
            }
            val shared = sharedView
            BackHandler {
                when {
                    shared != null -> closeSharedShipment()
                    auth.busy -> Unit
                    auth.signedIn -> login.logout(::finishAndRemoveTask)
                    else -> finishAndRemoveTask()
                }
            }
            LeechTheme {
                when {
                    shared != null -> ShipmentDetailsScreen(
                        shipment = shared.shipment,
                        onBack = ::closeSharedShipment
                    )
                    auth.signedIn -> ShipmentsRoute(shipments, ::shareShipment)
                    else -> LoginScreen(
                        form = auth.form,
                        message = auth.message,
                        onLoginChange = login::changeLogin,
                        onPasswordChange = login::changePassword,
                        onSubmit = login::submit,
                        busy = auth.busy,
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
        const val SHARED_SHIPMENT = "shared_shipment"
    }
}
