package com.example.leech.model

import android.net.Uri
import android.util.Base64
import com.example.leech.BuildConfig
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

object ShipmentSnapshotLink {
    private const val SCHEME = "leech"
    private const val HOST = "shipment"
    private const val VERSION = "v1"
    private const val WEB_PATH = "/shipment/v1"
    private const val MAX_LINK_LENGTH = 24_000
    private const val BASE64_FLAGS = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING

    fun hasSupportedAddress(uri: Uri): Boolean =
        (uri.scheme == SCHEME && uri.encodedAuthority == HOST) || isWebLink(uri)

    private fun isWebLink(uri: Uri): Boolean =
        BuildConfig.SHIPMENT_LINKS_HOST.isNotEmpty() &&
            (uri.scheme == "https" || uri.scheme == "http") &&
            uri.encodedAuthority == BuildConfig.SHIPMENT_LINKS_HOST &&
            uri.encodedPath == WEB_PATH

    fun encode(shipment: Shipment): Uri? {
        val bytes = ByteArrayOutputStream()
        try {
            DataOutputStream(bytes).use { output ->
                output.writeUTF(shipment.number)
                output.writeUTF(shipment.route)
                output.writeUTF(shipment.arrivalDate)
                output.writeUTF(shipment.status)
                output.writeBoolean(shipment.cost != null)
                shipment.cost?.let(output::writeUTF)
                output.writeUTF(shipment.cargo)
                output.writeStrings(shipment.stages)
                output.writeStrings(shipment.documents)
                output.writeUTF(shipment.manager)
            }
        } catch (_: IOException) {
            return null
        }
        val payload = Base64.encodeToString(bytes.toByteArray(), BASE64_FLAGS)
        val link = if (BuildConfig.SHIPMENT_LINKS_HOST.isEmpty()) {
            Uri.Builder().scheme(SCHEME).authority(HOST)
                .appendPath(VERSION).appendPath(payload).build()
        } else {
            Uri.Builder().scheme("https").authority(BuildConfig.SHIPMENT_LINKS_HOST)
                .path(WEB_PATH).fragment(payload).build()
        }
        return link.takeIf { it.toString().length <= MAX_LINK_LENGTH }
    }

    fun decode(uri: Uri): Shipment? {
        if (!hasSupportedAddress(uri) || uri.toString().length > MAX_LINK_LENGTH) return null
        val payload = if (isWebLink(uri)) {
            uri.fragment ?: return null
        } else {
            val path = uri.pathSegments
            if (path.size != 2 || path[0] != VERSION) return null
            path[1]
        }

        return try {
            val bytes = Base64.decode(payload, BASE64_FLAGS)
            DataInputStream(bytes.inputStream()).use { input ->
                val shipment = Shipment(
                    number = input.readUTF(),
                    route = input.readUTF(),
                    arrivalDate = input.readUTF(),
                    status = input.readUTF(),
                    cost = if (input.readBoolean()) input.readUTF() else null,
                    cargo = input.readUTF(),
                    stages = input.readStrings(),
                    documents = input.readStrings(),
                    manager = input.readUTF()
                )
                shipment.takeIf { input.read() == -1 }
            }
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IOException) {
            null
        }
    }

    private fun DataOutputStream.writeStrings(values: List<String>) {
        writeInt(values.size)
        values.forEach(::writeUTF)
    }

    private fun DataInputStream.readStrings(): List<String> {
        val size = readInt()
        // Each UTF field has at least a two-byte length prefix.
        if (size < 0 || size > available() / 2) throw IOException("Invalid snapshot list size")
        return List(size) { readUTF() }
    }
}
