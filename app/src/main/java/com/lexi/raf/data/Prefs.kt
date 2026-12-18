package com.lexi.raf.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray

/** Kalıcı ayarlar; değişince arayüz kendiliğinden güncellenir. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("raf", Context.MODE_PRIVATE)

    var grid by mutableStateOf(sp.getBoolean("grid", false)); private set
    var sort by mutableStateOf(runCatching { Sort.valueOf(sp.getString("sort", null) ?: "") }.getOrDefault(Sort.NAME)); private set
    var showHidden by mutableStateOf(sp.getBoolean("hidden", false)); private set

    var askDelete by mutableStateOf(sp.getBoolean("askDel", true)); private set
    fun updateAskDelete(v: Boolean) { askDelete = v; sp.edit().putBoolean("askDel", v).apply() }

    var history by mutableStateOf(sp.getString("hist", "")!!.split('\n').filter { it.isNotBlank() }); private set
    fun addHistory(q: String) {
        val v = q.trim(); if (v.isEmpty()) return
        history = (listOf(v) + history.filter { it != v }).take(5); sp.edit().putString("hist", history.joinToString("\n")).apply()
    }
    fun clearHistory() { history = emptyList(); sp.edit().remove("hist").apply() }

    var favorites by mutableStateOf(sp.getStringSet("favs", emptySet())!!.toSet()); private set
    private fun saveFavs(v: Set<String>) { favorites = v; sp.edit().putStringSet("favs", v).apply() }
    fun toggleFavorite(path: String) = saveFavs(if (path in favorites) favorites - path else favorites + path)
    fun moveFavorite(old: String, new: String) { if (old in favorites) saveFavs(favorites - old + new) }

    var askedNotif = sp.getBoolean("askedNotif", false); private set
    fun markAskedNotif() { askedNotif = true; sp.edit().putBoolean("askedNotif", true).apply() }

    var nets by mutableStateOf(loadNets()); private set
    private fun loadNets(): List<NetConn> = runCatching {
        val a = JSONArray(sp.getString("nets", "[]"))
        (0 until a.length()).mapNotNull { netFromJson(a.getJSONObject(it), Vault::open) }
    }.getOrDefault(emptyList())
    private fun storeNets(v: List<NetConn>) {
        nets = v
        val a = JSONArray(); v.forEach { a.put(netToJson(it, Vault.seal(it.pass))) }
        sp.edit().putString("nets", a.toString()).apply()
    }
    fun saveNet(c: NetConn) = storeNets(if (nets.any { it.id == c.id }) nets.map { if (it.id == c.id) c else it } else nets + c)
    fun removeNet(id: String) = storeNets(nets.filter { it.id != id })

    fun updateGrid(v: Boolean) { grid = v; sp.edit().putBoolean("grid", v).apply() }
    fun updateSort(v: Sort) { sort = v; sp.edit().putString("sort", v.name).apply() }
    fun updateHidden(v: Boolean) { showHidden = v; sp.edit().putBoolean("hidden", v).apply() }
}
