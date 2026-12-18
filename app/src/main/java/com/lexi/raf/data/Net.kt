package com.lexi.raf.data

import org.json.JSONObject
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.text.Collator

enum class NetType(val label: String, val port: Int) { SMB("SMB", 445), FTP("FTP", 21) }

/** Kayıtlı bir ağ konumu. [share] yalnızca SMB içindir. [pass] bellekte açık, diskte şifreli durur. */
data class NetConn(
    val id: String, val type: NetType, val name: String, val host: String, val port: Int,
    val share: String, val user: String, val pass: String,
) {
    val title: String get() = name.ifBlank { host }
    val address: String
        get() = "${type.label} · $host" + (if (port != type.port) ":$port" else "") + (if (type == NetType.SMB && share.isNotBlank()) "/$share" else "")
}

/** Diske yazım: şifre alanına [sealedPass] (şifrelenmiş hali) konur. */
fun netToJson(c: NetConn, sealedPass: String): JSONObject = JSONObject()
    .put("id", c.id).put("type", c.type.name).put("name", c.name).put("host", c.host)
    .put("port", c.port).put("share", c.share).put("user", c.user).put("pass", sealedPass)

fun netFromJson(o: JSONObject, unseal: (String) -> String): NetConn? = runCatching {
    NetConn(
        o.getString("id"), NetType.valueOf(o.getString("type")), o.optString("name"), o.getString("host"),
        o.getInt("port"), o.optString("share"), o.optString("user"), unseal(o.optString("pass")),
    )
}.getOrNull()

/** Formdaki eksikleri bulur; sorun yoksa null. */
fun netProblem(type: NetType, host: String, port: String, share: String): String? = when {
    host.isBlank() -> "Sunucu adresi gerekli"
    port.toIntOrNull()?.let { it in 1..65535 } != true -> "Port 1 ile 65535 arasında olmalı"
    type == NetType.SMB && share.isBlank() -> "Paylaşım adı gerekli"
    else -> null
}

/** Uzak dosyadan rastgele konumlu okuma (indirmeden oynatma için). */
interface RandomSource : Closeable {
    val size: Long
    /** Okunan bayt sayısı; dosya sonunda -1. */
    fun readAt(pos: Long, buf: ByteArray, off: Int, len: Int): Int
}

data class RemoteEntry(val name: String, val isDir: Boolean, val size: Long, val modified: Long)

/** Uzak dosya sistemi. Yollar "/" ile ayrılır, başında "/" olmaz; "" köktür. */
interface RemoteFs : Closeable {
    /** Bağlanınca açılacak klasör (FTP'de kullanıcının ev klasörü). */
    val home: String
    fun list(path: String): List<RemoteEntry>
    fun mkdir(path: String)
    fun read(path: String, block: (InputStream) -> Unit)
    fun write(path: String, block: (OutputStream) -> Unit)
    /** Kalıcı olarak siler; klasörler içindekilerle birlikte silinir. */
    fun delete(path: String, isDir: Boolean)
    fun rename(from: String, to: String)
    /** Destekleniyorsa (SMB) dosyayı rastgele okumaya açar; desteklenmiyorsa null. */
    fun random(path: String): RandomSource? = null
}

fun joinPath(dir: String, name: String): String = if (dir.isEmpty()) name else "$dir/$name"
fun parentPath(path: String): String = path.substringBeforeLast('/', "")

fun sortRemote(list: List<RemoteEntry>): List<RemoteEntry> {
    val coll = Collator.getInstance(TR).apply { strength = Collator.PRIMARY }
    return list.sortedWith(compareBy<RemoteEntry> { !it.isDir }.then { a, b -> coll.compare(a.name, b.name) })
}

/** [names] içinde yoksa adın kendisi, varsa "Ad (2).uzantı", "Ad (3).uzantı" … */
fun uniqueIn(names: Set<String>, name: String): String {
    if (name !in names) return name
    val dot = name.lastIndexOf('.')
    val (base, ext) = if (dot > 0) name.substring(0, dot) to name.substring(dot) else name to ""
    var i = 2
    while ("$base ($i)$ext" in names) i++
    return "$base ($i)$ext"
}

/** Ağ ile yerel depolama arasında aktarım. Var olan hiçbir dosyanın üzerine yazılmaz. */
object NetOps {
    private const val BUF = 256 * 1024

    private fun pump(i: InputStream, o: OutputStream, onBytes: (Long) -> Unit) {
        val buf = ByteArray(BUF)
        while (true) { val n = i.read(buf); if (n < 0) break; o.write(buf, 0, n); onBytes(n.toLong()) }
    }

    /** [entries] (dirPath içindeki öğeler) yerel [dest] klasörüne iner; indirilen üst düzey öğe sayısını döndürür. */
    fun download(fs: RemoteFs, dirPath: String, entries: List<RemoteEntry>, dest: File, progress: (Float) -> Unit): Int {
        if (!dest.exists() && !dest.mkdirs()) throw java.io.IOException("${dest.name} klasörü oluşturulamadı")
        // Önce ağacı çıkar: (uzak yol, yerel dosya, boyut)
        val plan = ArrayList<Triple<String, File, Long>>()
        fun walk(remote: String, e: RemoteEntry, local: File) {
            if (e.isDir) {
                if (!local.exists() && !local.mkdirs()) throw java.io.IOException("${local.name} klasörü oluşturulamadı")
                fs.list(remote).forEach { walk(joinPath(remote, it.name), it, File(local, it.name)) }
            } else plan += Triple(remote, local, e.size)
        }
        entries.forEach { e -> walk(joinPath(dirPath, e.name), e, File(dest, Ops.uniqueName(dest, e.name))) }
        val total = plan.sumOf { it.third }.coerceAtLeast(1)
        var done = 0L
        plan.forEach { (remote, local, _) ->
            fs.read(remote) { i -> local.outputStream().use { o -> pump(i, o) { n -> done += n; progress((done.toFloat() / total).coerceAtMost(1f)) } } }
        }
        progress(1f)
        return entries.size
    }

    /** Yerel [files] uzak [dirPath] klasörüne yüklenir; aynı adda öğe varsa "(2)" eki alır. */
    fun upload(fs: RemoteFs, files: List<File>, dirPath: String, progress: (Float) -> Unit): Int {
        fun sizeOf(f: File): Long = if (f.isDirectory) f.listFiles()?.sumOf { sizeOf(it) } ?: 0L else f.length()
        val total = files.sumOf { sizeOf(it) }.coerceAtLeast(1)
        var done = 0L
        fun put(f: File, remote: String) {
            if (f.isDirectory) {
                fs.mkdir(remote)
                f.listFiles()?.forEach { put(it, joinPath(remote, it.name)) }
            } else fs.write(remote) { o -> f.inputStream().use { i -> pump(i, o) { n -> done += n; progress((done.toFloat() / total).coerceAtMost(1f)) } } }
        }
        val taken = fs.list(dirPath).map { it.name }.toMutableSet()
        files.forEach { f ->
            val name = uniqueIn(taken, f.name)
            taken += name
            put(f, joinPath(dirPath, name))
        }
        progress(1f)
        return files.size
    }
}
