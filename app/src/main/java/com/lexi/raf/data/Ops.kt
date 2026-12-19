package com.lexi.raf.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Çakışan bir ad için ne yapılacağı. */
enum class Clash { KEEP_BOTH, REPLACE, SKIP }

/** Dosya işlemleri. Hepsi arka plan iş parçacığında çağrılmalı; ilerleme 0..1 olarak bildirilir. */
object Ops {

    /** "Rapor.pdf" hedefte varsa "Rapor (2).pdf", "Rapor (3).pdf" … */
    fun uniqueName(dir: File, name: String): String {
        if (!File(dir, name).exists()) return name
        val dot = name.lastIndexOf('.')
        val (base, ext) = if (dot > 0) name.substring(0, dot) to name.substring(dot) else name to ""
        var i = 2
        while (File(dir, "$base ($i)$ext").exists()) i++
        return "$base ($i)$ext"
    }

    fun isInside(child: File, parent: File): Boolean =
        child.canonicalPath == parent.canonicalPath || child.canonicalPath.startsWith(parent.canonicalPath + "/")

    fun clashes(srcs: List<File>, dest: File): List<File> = srcs.filter { File(dest, it.name).exists() && it.parentFile?.canonicalPath != dest.canonicalPath }

    private fun sizeOf(f: File): Long = if (f.isDirectory) f.listFiles()?.sumOf { sizeOf(it) } ?: 0L else f.length()

    /**
     * Kopyalar ya da taşır. Aynı klasöre kopyalamada otomatik "(2)" eki verilir.
     * Döndürdüğü: başarıyla işlenen öğe sayısı.
     */
    fun transfer(srcs: List<File>, dest: File, move: Boolean, clash: Clash, onMoved: (from: File, to: File) -> Unit = { _, _ -> }, progress: (Float) -> Unit): Int {
        srcs.forEach { if (it.isDirectory && isInside(dest, it)) throw IOException("Klasör kendi içine ${if (move) "taşınamaz" else "kopyalanamaz"}") }
        val total = srcs.sumOf { sizeOf(it) }.coerceAtLeast(1)
        var done = 0L
        var count = 0
        for (src in srcs) {
            val sameDir = src.parentFile?.canonicalPath == dest.canonicalPath
            if (move && sameDir) { count++; continue }
            var target = File(dest, src.name)
            if (target.exists()) {
                when {
                    sameDir -> target = File(dest, uniqueName(dest, src.name))
                    clash == Clash.SKIP -> { done += sizeOf(src); continue }
                    clash == Clash.KEEP_BOTH -> target = File(dest, uniqueName(dest, src.name))
                    clash == Clash.REPLACE -> if (!target.deleteRecursively()) throw IOException("${target.name} değiştirilemedi")
                }
            }
            // Aynı birimde taşıma: anında yeniden adlandırma
            if (move && src.renameTo(target)) {
                onMoved(src, target)
                done += sizeOf(target); progress(done.toFloat() / total); count++; continue
            }
            copyTree(src, target) { n -> done += n; progress(done.toFloat() / total) }
            if (move && !src.deleteRecursively()) throw IOException("${src.name} kopyalandı ama eski yerinden silinemedi")
            if (move) onMoved(src, target)
            count++
        }
        progress(1f)
        return count
    }

    private fun copyTree(src: File, dst: File, onBytes: (Long) -> Unit) {
        if (src.isDirectory) {
            if (!dst.exists() && !dst.mkdirs()) throw IOException("${dst.name} klasörü oluşturulamadı")
            src.listFiles()?.forEach { copyTree(it, File(dst, it.name), onBytes) }
        } else {
            src.inputStream().use { i ->
                dst.outputStream().use { o ->
                    val buf = ByteArray(256 * 1024)
                    while (true) { val n = i.read(buf); if (n < 0) break; o.write(buf, 0, n); onBytes(n.toLong()) }
                }
            }
            dst.setLastModified(src.lastModified())
        }
    }

    /** Tek dosyayı ilerleme bildirerek kopyalar (hedef varsa "(2)" eki alır); oluşan dosyayı döndürür. */
    fun copyFile(src: File, destDir: File, name: String, progress: (Float) -> Unit): File {
        if (!destDir.exists() && !destDir.mkdirs()) throw IOException("${destDir.name} klasörü oluşturulamadı")
        val out = File(destDir, uniqueName(destDir, name))
        val total = src.length().coerceAtLeast(1)
        var done = 0L
        copyTree(src, out) { n -> done += n; progress(done.toFloat() / total) }
        progress(1f)
        return out
    }

    fun rename(f: File, newName: String): File {
        val name = newName.trim()
        require(name.isNotEmpty() && !name.contains('/')) { "Geçersiz ad" }
        val target = File(f.parentFile, name)
        if (target.exists()) throw IOException("Bu adda bir öğe zaten var")
        if (!f.renameTo(target)) throw IOException("Yeniden adlandırılamadı")
        return target
    }

    fun mkdir(parent: File, name: String): File {
        val n = name.trim()
        require(n.isNotEmpty() && !n.contains('/')) { "Geçersiz ad" }
        val f = File(parent, n)
        if (f.exists()) throw IOException("Bu adda bir öğe zaten var")
        if (!f.mkdirs()) throw IOException("Klasör oluşturulamadı")
        return f
    }

    // ---- ZIP ----

    /** Şifreli ZIP (AES-256, zip4j): çoğu arşiv uygulaması ve Windows için 7-Zip/WinRAR açabilir. */
    fun zipEncrypted(srcs: List<File>, out: File, password: String, progress: (Float) -> Unit) {
        val total = srcs.sumOf { sizeOf(it) }.coerceAtLeast(1)
        var done = 0L
        val params = net.lingala.zip4j.model.ZipParameters().apply {
            isEncryptFiles = true
            encryptionMethod = net.lingala.zip4j.model.enums.EncryptionMethod.AES
            aesKeyStrength = net.lingala.zip4j.model.enums.AesKeyStrength.KEY_STRENGTH_256
        }
        try {
            net.lingala.zip4j.ZipFile(out, password.toCharArray()).use { z ->
                for (f in srcs) {
                    if (f.isDirectory) z.addFolder(f, params) else z.addFile(f, params)
                    done += sizeOf(f); progress(done.toFloat() / total)
                }
            }
        } catch (e: Exception) { out.delete(); throw IOException("Şifreli arşiv oluşturulamadı: ${e.message}") }
        progress(1f)
    }

    fun zip(srcs: List<File>, out: File, progress: (Float) -> Unit) {
        val total = srcs.sumOf { sizeOf(it) }.coerceAtLeast(1)
        var done = 0L
        ZipOutputStream(out.outputStream().buffered()).use { z ->
            fun add(f: File, path: String) {
                if (f.isDirectory) {
                    z.putNextEntry(ZipEntry("$path/")); z.closeEntry()
                    f.listFiles()?.forEach { add(it, "$path/${it.name}") }
                } else {
                    z.putNextEntry(ZipEntry(path).apply { time = f.lastModified() })
                    f.inputStream().use { i ->
                        val buf = ByteArray(256 * 1024)
                        while (true) { val n = i.read(buf); if (n < 0) break; z.write(buf, 0, n); done += n; progress(done.toFloat() / total) }
                    }
                    z.closeEntry()
                }
            }
            srcs.forEach { add(it, it.name) }
        }
        progress(1f)
    }

    val archiveExts = setOf("zip", "rar", "7z")

    /** Arşivi (ZIP, RAR, 7Z) yanındaki yeni bir klasöre çıkarır; yarım kalırsa oluşturduğu klasörü temizler. */
    fun extract(archive: File, password: String? = null, progress: (Float) -> Unit): File {
        val top = Arc.children(Arc.list(archive, password), "").map { it.path }.toSet()
        val parent = archive.parentFile!!
        val dir = File(parent, uniqueName(parent, archive.nameWithoutExtension))
        if (!dir.mkdirs()) throw IOException("Klasör oluşturulamadı")
        try { Arc.extract(archive, top, "", dir, password, progress) } catch (e: Exception) { dir.deleteRecursively(); throw e }
        return dir
    }

    /** Toplu adlandırmada bir öğenin yeni adı: "Tatil 007.jpg" (uzantı korunur, klasörde uzantı aranmaz). */
    fun numbered(name: String, isDir: Boolean, base: String, n: Int, width: Int): String {
        val dot = name.lastIndexOf('.')
        val ext = if (!isDir && dot > 0) name.substring(dot) else ""
        return "${base.trim()} ${n.toString().padStart(width, '0')}$ext"
    }

    /** Öğeleri verilen sırayla "Ad 001", "Ad 002" … diye adlandırır. Hiçbir şeyin üzerine yazmaz; hata olursa geri alır. */
    fun batchRename(files: List<File>, base: String): List<File> {
        val b = base.trim()
        require(b.isNotEmpty() && !b.contains('/')) { "Geçersiz ad" }
        val width = maxOf(3, files.size.toString().length)
        val targets = files.mapIndexed { i, f -> File(f.parentFile, numbered(f.name, f.isDirectory, b, i + 1, width)) }
        val sources = files.map { it.path }.toSet()
        targets.firstOrNull { it.exists() && it.path !in sources }?.let { throw IOException("${it.name} zaten var") }
        // İki aşama: önce geçici adlar (kaynaklar birbirinin hedefi olabilir), sonra asıl adlar
        val stamp = System.nanoTime()
        val temps = ArrayList<File>()
        try {
            files.forEachIndexed { i, f ->
                val t = File(f.parentFile, ".raf-ad-$stamp-$i")
                if (!f.renameTo(t)) throw IOException("${f.name} yeniden adlandırılamadı")
                temps += t
            }
            temps.forEachIndexed { i, t -> if (!t.renameTo(targets[i])) throw IOException("${files[i].name} yeniden adlandırılamadı") }
        } catch (e: Exception) {
            temps.forEachIndexed { i, t -> if (t.exists()) t.renameTo(files[i]) else if (targets[i].exists() && !files[i].exists()) targets[i].renameTo(files[i]) }
            throw e
        }
        return targets
    }

    /** ZIP'i yanındaki yeni bir klasöre çıkarır ("Arşiv.zip" -> "Arşiv/"). */
    fun unzip(zip: File, progress: (Float) -> Unit): File {
        val parent = zip.parentFile!!
        val dir = File(parent, uniqueName(parent, zip.nameWithoutExtension))
        if (!dir.mkdirs()) throw IOException("Klasör oluşturulamadı")
        val total = zip.length().coerceAtLeast(1)
        val counter = CountingStream(zip.inputStream())
        ZipInputStream(counter.buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val out = File(dir, e.name)
                if (!isInside(out, dir)) throw IOException("Arşivde güvensiz yol var")
                if (e.isDirectory) out.mkdirs() else {
                    out.parentFile?.mkdirs()
                    out.outputStream().use { z.copyTo(it, 256 * 1024) }
                    if (e.time > 0) out.setLastModified(e.time)
                }
                progress(counter.count.toFloat() / total)
            }
        }
        progress(1f)
        return dir
    }

    private class CountingStream(private val s: java.io.InputStream) : java.io.InputStream() {
        var count = 0L
        override fun read(): Int = s.read().also { if (it >= 0) count++ }
        override fun read(b: ByteArray, off: Int, len: Int): Int = s.read(b, off, len).also { if (it > 0) count += it }
        override fun close() = s.close()
    }
}

/**
 * Çöp kutusu: silinen öğeler aynı birimdeki gizli ".raf-cop" klasörüne taşınır (anında, yer değiştirmeden).
 * Hangi öğenin nereden geldiği "index.json" dosyasında tutulur.
 */
object Trash {
    data class Item(val id: String, val name: String, val orig: String, val time: Long, val dir: File) {
        val file get() = File(dir, id)
    }

    fun dirFor(volRoot: File) = File(volRoot, ".raf-cop")

    private fun read(dir: File): MutableList<Item> {
        val f = File(dir, "index.json")
        if (!f.exists()) return mutableListOf()
        val a = runCatching { JSONArray(f.readText()) }.getOrElse { JSONArray() }
        return (0 until a.length()).map { a.getJSONObject(it) }
            .map { Item(it.getString("id"), it.getString("name"), it.getString("orig"), it.getLong("time"), dir) }
            .filter { it.file.exists() }.toMutableList()
    }

    private fun write(dir: File, items: List<Item>) {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("orig", it.orig).put("time", it.time)) }
        File(dir, "index.json").writeText(a.toString())
    }

    /** Öğeleri çöpe taşır; geri almak için kimliklerini döndürür. */
    @Synchronized
    fun move(files: List<File>, volRoot: File): List<String> {
        val dir = dirFor(volRoot)
        if (!dir.exists()) { dir.mkdirs(); File(dir, ".nomedia").createNewFile() }
        val items = read(dir)
        val ids = ArrayList<String>()
        val now = System.currentTimeMillis()
        files.forEachIndexed { i, f ->
            val id = "${now}_$i"
            if (!f.renameTo(File(dir, id))) throw IOException("${f.name} çöpe taşınamadı")
            items += Item(id, f.name, f.path, now, dir); ids += id
        }
        write(dir, items)
        return ids
    }

    /** Eski yerine geri koyar; aynı adda öğe varsa "(2)" eki verir. */
    @Synchronized
    fun restore(ids: List<String>, volRoot: File): Int {
        val dir = dirFor(volRoot)
        val items = read(dir)
        var n = 0
        items.filter { it.id in ids }.forEach { it ->
            val orig = File(it.orig)
            val parent = orig.parentFile!!.apply { mkdirs() }
            if (it.file.renameTo(File(parent, Ops.uniqueName(parent, orig.name)))) { items.remove(it); n++ }
        }
        write(dir, items)
        return n
    }

    /** Tüm birimlerdeki çöp öğeleri, en yeni önce. */
    @Synchronized
    fun list(volRoots: List<File>): List<Item> = volRoots.flatMap { read(dirFor(it)) }.sortedByDescending { it.time }

    /** Kalıcı olarak siler (geri alınamaz). */
    @Synchronized
    fun purge(items: List<Item>) {
        items.groupBy { it.dir }.forEach { (dir, its) ->
            its.forEach { it.file.deleteRecursively() }
            write(dir, read(dir).filter { r -> its.none { it.id == r.id } })
        }
    }

    /** 30 günden eski öğeleri siler. */
    fun purgeOld(volRoots: List<File>, now: Long = System.currentTimeMillis()) {
        val old = list(volRoots).filter { now - it.time > 30L * 24 * 3600 * 1000 }
        if (old.isNotEmpty()) purge(old)
    }

    /** Geri yükleme: öğeleri kendi birimlerine göre. */
    fun restoreItems(items: List<Item>): Int = items.groupBy { it.dir.parentFile!! }.entries.sumOf { (root, its) -> restore(its.map { it.id }, root) }
}
