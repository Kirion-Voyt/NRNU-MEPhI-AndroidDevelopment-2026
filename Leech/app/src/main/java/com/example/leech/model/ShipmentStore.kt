package com.example.leech.model

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ShipmentStore(context: Context) {
    private val preferences = context.getSharedPreferences("shipments", Context.MODE_PRIVATE)

    fun load(): List<Shipment> {
        //val saved = "[]"
        val saved = preferences.getString("items", null) ?: return demoShipments
        val items = JSONArray(saved)
        return List(items.length()) { index ->
            val item = items.getJSONObject(index)
            Shipment(
                number = item.getString("number"),
                route = item.getString("route"),
                arrivalDate = item.getString("arrivalDate"),
                status = item.getString("status"),
                cost = if (item.isNull("cost")) null else item.getString("cost"),
                cargo = item.getString("cargo"),
                stages = item.getJSONArray("stages").strings(),
                documents = item.getJSONArray("documents").strings(),
                manager = item.getString("manager")
            )
        }
    }

    fun nextNumber(items: List<Shipment>): Int =
        preferences.getInt("nextNumber", (items.maxOfOrNull { it.number.toInt() } ?: 0) + 1)

    fun save(items: List<Shipment>, nextNumber: Int) {
        val saved = JSONArray()
        items.forEach { shipment ->
            saved.put(JSONObject().apply {
                put("number", shipment.number)
                put("route", shipment.route)
                put("arrivalDate", shipment.arrivalDate)
                put("status", shipment.status)
                put("cost", shipment.cost)
                put("cargo", shipment.cargo)
                put("stages", JSONArray(shipment.stages))
                put("documents", JSONArray(shipment.documents))
                put("manager", shipment.manager)
            })
        }
        preferences.edit().putString("items", saved.toString()).putInt("nextNumber", nextNumber).apply()
    }

    private fun JSONArray.strings() = List(length(), ::getString)
}
