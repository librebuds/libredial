package com.librebuds.libredial

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

data class Tile(val id: Long, val name: String, val lookup: String, val address: String, val method: Method) {
    fun fill(intent: Intent): Intent = intent.setData(Uri.parse(lookup))
        .putExtra(CallActivity.METHOD, method.name)
        .putExtra(CallActivity.ADDRESS, address)
        .putExtra(CallActivity.NAME, name)
}

object TileJson {
    fun encode(tiles: List<Tile>): String = JSONArray().apply {
        tiles.forEach {
            put(JSONObject().put("id", it.id).put("name", it.name).put("lookup", it.lookup)
                .put("address", it.address).put("method", it.method.name))
        }
    }.toString()

    /** Adds imported tiles after the existing ones, skips duplicates and gives every new tile its own id. */
    fun merge(old: List<Tile>, new: List<Tile>): List<Tile> {
        val seen = old.map { it.copy(id = 0) }.toMutableSet()
        var id = (old.maxOfOrNull { it.id } ?: 0) + 1
        return old + new.filter { seen.add(it.copy(id = 0)) }.map { it.copy(id = id++) }
    }

    fun decode(text: String): List<Tile> {
        val array = JSONArray(text)
        return (0 until array.length()).mapNotNull { i ->
            val o = array.getJSONObject(i)
            val method = Method.entries.find { it.name == o.getString("method") } ?: return@mapNotNull null
            Tile(o.getLong("id"), o.getString("name"), o.getString("lookup"), o.getString("address"), method)
        }
    }
}

class Store(private val context: Context) {
    private val prefs = context.getSharedPreferences("tiles", Context.MODE_PRIVATE)

    var tiles: List<Tile>
        get() = TileJson.decode(prefs.getString("tiles", "[]")!!)
        set(value) { prefs.edit().putString("tiles", TileJson.encode(value)).apply(); TileWidget.refresh(context) }
    var columns: Int
        get() = prefs.getInt("columns", 4).coerceIn(3, 6)
        set(value) { prefs.edit().putInt("columns", value).apply(); TileWidget.refresh(context) }
    var showNames: Boolean
        get() = prefs.getBoolean("names", true)
        set(value) { prefs.edit().putBoolean("names", value).apply(); TileWidget.refresh(context) }
}
