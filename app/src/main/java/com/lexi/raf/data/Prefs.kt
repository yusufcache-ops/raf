package com.lexi.raf.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray

/** Kalıcı ayarlar; değişince arayüz kendiliğinden güncellenir. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("raf", Context.MODE_PRIVATE)

    var sort by mutableStateOf(runCatching { Sort.valueOf(sp.getString("sort", null) ?: "") }.getOrDefault(Sort.NAME)); private set
    var showHidden by mutableStateOf(sp.getBoolean("hidden", false)); private set

    var askDelete by mutableStateOf(sp.getBoolean("askDel", true)); private set
    fun updateAskDelete(v: Boolean) { askDelete = v; sp.edit().putBoolean("askDel", v).apply() }
    /** 0 Sistemi izle, 1 Açık, 2 Koyu. */
    var theme by mutableStateOf(sp.getInt("theme", 0)); private set
    fun updateTheme(v: Int) { theme = v; sp.edit().putInt("theme", v).apply() }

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

    /** Etiketler: dosya yolu -> etiket numaraları. */
    var tags by mutableStateOf(loadTags()); private set
    private fun loadTags(): Map<String, Set<Int>> = runCatching {
        val o = org.json.JSONObject(sp.getString("tags", "{}")!!)
        o.keys().asSequence().associateWith { k -> o.getJSONArray(k).let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() } }
    }.getOrDefault(emptyMap())
    private fun storeTags(v: Map<String, Set<Int>>) {
        tags = v.filterValues { it.isNotEmpty() }
        val o = org.json.JSONObject(); tags.forEach { (k, ids) -> o.put(k, JSONArray(ids.sorted())) }
        sp.edit().putString("tags", o.toString()).apply()
    }
    fun toggleTag(path: String, id: Int) { val cur = tags[path].orEmpty(); storeTags(tags + (path to if (id in cur) cur - id else cur + id)) }
    fun moveTags(old: String, new: String) { tags[old]?.let { storeTags(tags - old + (new to it)) } }
    fun pathsWith(id: Int): List<String> = tags.filterValues { id in it }.keys.toList()

    /** Etiket listesi; eski sürümün 5 sabit etiketi (adları değiştirilmiş olabilir) aynı kimliklerle taşınır. */
    var tagList by mutableStateOf(loadTagList()); private set
    private fun loadTagList(): List<Tag> {
        sp.getString("tagList", null)?.let { raw ->
            runCatching {
                val a = JSONArray(raw)
                return (0 until a.length()).map { a.getJSONObject(it) }.map { Tag(it.getInt("id"), it.getString("name"), it.getInt("color")) }
            }
        }
        return TAG_NAMES.indices.map { Tag(it, sp.getString("tagName$it", null) ?: TAG_NAMES[it], it) }
    }
    private fun saveTagList(v: List<Tag>) {
        tagList = v
        val a = JSONArray(); v.forEach { a.put(org.json.JSONObject().put("id", it.id).put("name", it.name).put("color", it.color)) }
        sp.edit().putString("tagList", a.toString()).apply()
    }
    fun tag(id: Int): Tag? = tagList.firstOrNull { it.id == id }
    /** Yeni etiket; kimliğini döndürür. */
    fun addTag(name: String, color: Int): Int {
        val id = (tagList.maxOfOrNull { it.id } ?: -1) + 1
        saveTagList(tagList + Tag(id, name.trim().take(24).ifEmpty { "Etiket" }, color)); return id
    }
    fun updateTag(id: Int, name: String, color: Int) {
        saveTagList(tagList.map { if (it.id == id) it.copy(name = name.trim().take(24).ifEmpty { it.name }, color = color) else it })
    }
    /** Etiketi siler ve tüm öğelerden kaldırır (dosyalara dokunmaz). */
    fun deleteTag(id: Int) {
        saveTagList(tagList.filter { it.id != id })
        storeTags(tags.mapValues { it.value - id })
    }

    /** Taşınan öğenin (ve klasörse içindekilerin) favori ve etiketleri yeni yolu izler. */
    fun movePaths(old: String, new: String) {
        fun map(p: String) = when { p == old -> new; p.startsWith("$old/") -> new + p.removePrefix(old); else -> p }
        if (favorites.any { map(it) != it }) saveFavs(favorites.map(::map).toSet())
        if (tags.keys.any { map(it) != it }) storeTags(tags.mapKeys { map(it.key) })
    }

    /** Silinen öğelerin (ve klasörse içindekilerin) favori ve etiketleri kaldırılır. */
    fun forgetPaths(paths: Collection<String>) {
        if (paths.isEmpty()) return
        fun gone(p: String) = paths.any { p == it || p.startsWith("$it/") }
        if (favorites.any(::gone)) saveFavs(favorites.filterNot(::gone).toSet())
        if (tags.keys.any(::gone)) storeTags(tags.filterKeys { !gone(it) })
    }

    /** Artık var olmayan dosyaların favori ve etiketlerini temizler (takılı olmayan kartlar ve Android/data hariç). */
    fun pruneMissing() {
        fun missing(p: String): Boolean {
            if (Regex("/Android/(data|obb)(/|$)").containsMatchIn(p)) return false
            val f = java.io.File(p)
            if (f.exists()) return false
            val root = Regex("^/storage/[^/]+(/\\d+)?").find(p)?.value ?: return false
            return java.io.File(root).exists()
        }
        forgetPaths((favorites + tags.keys).filter(::missing))
    }

    fun updateSort(v: Sort) { sort = v; sp.edit().putString("sort", v.name).apply() }
    /** Sıralama yönü ters mi (aynı ölçüte tekrar dokununca çevrilir). */
    var sortRev by mutableStateOf(sp.getBoolean("sortRev", false)); private set
    fun updateSortRev(v: Boolean) { sortRev = v; sp.edit().putBoolean("sortRev", v).apply() }
    fun updateHidden(v: Boolean) { showHidden = v; sp.edit().putBoolean("hidden", v).apply() }
}
