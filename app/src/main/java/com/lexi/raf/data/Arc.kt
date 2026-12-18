package com.lexi.raf.data

import com.github.junrar.Archive
import com.github.junrar.exception.RarException
import com.github.junrar.exception.WrongPasswordException
import org.apache.commons.compress.PasswordRequiredException
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.charset.Charset
import java.text.Collator
import java.util.Locale
import java.util.zip.ZipException
import java.util.zip.ZipFile

/** Arşivin içindeki bir öğe. [path] "/" ile ayrılır, başında ve sonunda "/" olmaz. */
data class ArcEntry(val path: String, val isDir: Boolean, val size: Long, val modified: Long) {
    val name: String get() = path.substringAfterLast('/')
    val parent: String get() = path.substringBeforeLast('/', "")
}

/** Arşiv şifre istiyor ([wrong] = false) ya da verilen şifre tutmadı ([wrong] = true). */
class ArcPasswordException(val wrong: Boolean) : IOException(if (wrong) "Şifre yanlış ya da arşiv bozuk" else "Bu arşiv şifreli")

/** Arşivlerin (ZIP, RAR, 7Z) içinde çıkarmadan gezinme ve seçilenleri çıkarma. */
object Arc {
    private const val BUF = 256 * 1024

    private fun norm(raw: String): String = raw.replace('\\', '/').split('/').filter { it.isNotEmpty() && it != "." }.joinToString("/")

    /** Adlar UTF-8 değilse (eski Türkçe ZIP'ler) DOS Türkçe kod sayfasıyla yeniden dener. */
    private fun openZip(f: File): ZipFile {
        try {
            val z = ZipFile(f)
            try { for (e in z.entries()) e.name; return z } catch (e: Exception) { z.close(); throw e }
        } catch (e: Exception) {
            if (e !is IllegalArgumentException && e !is ZipException) throw e
            return ZipFile(f, runCatching { Charset.forName("IBM857") }.getOrDefault(Charsets.ISO_8859_1))
        }
    }

    /** Öğeleri sırayla gezer; [want] true dönerse [sink]'e öğeyi ve içeriğini bir akışa yazan işlevi verir. */
    private fun visit(f: File, password: String?, want: (ArcEntry) -> Boolean, sink: (ArcEntry, (OutputStream) -> Unit) -> Unit) {
        val hasPw = !password.isNullOrEmpty()
        when (f.extension.lowercase(Locale.ROOT)) {
            "rar" -> try {
                (if (hasPw) Archive(f, password) else Archive(f)).use { a ->
                    val headers = a.fileHeaders
                    // Başlıkları da şifreli arşiv: şifre yoksa ya da yanlışsa liste boş gelir
                    if (a.isEncrypted && headers.isEmpty()) throw ArcPasswordException(hasPw)
                    for (h in headers) {
                        val e = ArcEntry(norm(h.fileName), h.isDirectory, h.fullUnpackSize, h.mTime?.time ?: 0L)
                        if (e.path.isEmpty() || !want(e)) continue
                        if (h.isEncrypted && !hasPw) throw ArcPasswordException(false)
                        sink(e) { o -> try { a.extractFile(h, o) } catch (x: RarException) { if (h.isEncrypted) throw ArcPasswordException(true) else throw x } }
                    }
                }
            } catch (e: RarException) {
                if (e is WrongPasswordException) throw ArcPasswordException(hasPw) // RAR5: şifre yok ya da tutmadı
                throw IOException("RAR açılamadı: dosya bozuk ya da biçimi desteklenmiyor")
            }
            "7z" -> {
                // Okuma hataları: şifre yoksa "şifre gerekli", şifre verilmişse büyük olasılıkla yanlış şifre
                fun <T> rd(block: () -> T): T = try { block() } catch (e: Exception) {
                    if (e is PasswordRequiredException) throw ArcPasswordException(false)
                    if (hasPw && (e is IOException || e is RuntimeException)) throw ArcPasswordException(true) else throw e
                }
                val builder = SevenZFile.builder().setFile(f)
                if (hasPw) builder.setPassword(password!!.toCharArray())
                rd { builder.get() }.use { z ->
                    val buf = ByteArray(BUF)
                    while (true) {
                        val en = rd { z.nextEntry } ?: break
                        val e = ArcEntry(norm(en.name), en.isDirectory, en.size, if (en.hasLastModifiedDate) en.lastModifiedDate.time else 0L)
                        if (e.path.isEmpty() || !want(e)) continue
                        sink(e) { o -> while (true) { val n = rd { z.read(buf) }; if (n < 0) break; o.write(buf, 0, n) } }
                    }
                }
            }
            else -> {
                val zf = net.lingala.zip4j.ZipFile(f)
                val encrypted = runCatching { zf.isEncrypted }.getOrDefault(false)
                if (!encrypted) {
                    runCatching { zf.close() }
                    openZip(f).use { z ->
                        for (en in z.entries()) {
                            val e = ArcEntry(norm(en.name), en.isDirectory, en.size.coerceAtLeast(0), en.time.coerceAtLeast(0))
                            if (e.path.isEmpty() || !want(e)) continue
                            sink(e) { o -> z.getInputStream(en).use { it.copyTo(o, BUF) } }
                        }
                    }
                } else zf.use {
                    if (hasPw) zf.setPassword(password!!.toCharArray())
                    val buf = ByteArray(BUF)
                    for (h in zf.fileHeaders) {
                        val e = ArcEntry(norm(h.fileName), h.isDirectory, h.uncompressedSize.coerceAtLeast(0), h.lastModifiedTimeEpoch.coerceAtLeast(0))
                        if (e.path.isEmpty() || !want(e)) continue
                        if (h.isEncrypted && !hasPw) throw ArcPasswordException(false)
                        fun <T> rd(block: () -> T): T = try { block() } catch (x: IOException) { if (h.isEncrypted) throw ArcPasswordException(true) else throw x }
                        sink(e) { o -> rd { zf.getInputStream(h) }.use { i -> while (true) { val n = rd { i.read(buf) }; if (n < 0) break; o.write(buf, 0, n) } } }
                    }
                }
            }
        }
    }

    /** Arşivdeki tüm öğeler; yalnızca dosya yolu olarak geçen klasörler de eklenir. */
    fun list(f: File, password: String? = null): List<ArcEntry> {
        val map = LinkedHashMap<String, ArcEntry>()
        visit(f, password, { e -> map[e.path] = e; false }) { _, _ -> }
        for (e in map.values.toList()) {
            var p = e.parent
            while (p.isNotEmpty() && p !in map) { map[p] = ArcEntry(p, true, 0, 0); p = p.substringBeforeLast('/', "") }
        }
        return map.values.toList()
    }

    /** [dir] klasörünün doğrudan içindekiler: klasörler önce, ada göre. */
    fun children(all: List<ArcEntry>, dir: String): List<ArcEntry> {
        val coll = Collator.getInstance(TR).apply { strength = Collator.PRIMARY }
        return all.filter { it.parent == dir }.sortedWith(compareBy<ArcEntry> { !it.isDir }.then { a, b -> coll.compare(a.name, b.name) })
    }

    /**
     * [paths] (klasörler içindekilerle birlikte) [dest] klasörüne çıkarılır; yollar [base] klasörüne göredir.
     * Var olan hiçbir şeyin üzerine yazılmaz: çakışan üst düzey ad "(2)" eki alır. Çıkarılan üst düzey öğe sayısını döndürür.
     */
    fun extract(f: File, paths: Set<String>, base: String, dest: File, password: String? = null, progress: (Float) -> Unit): Int {
        if (!dest.exists() && !dest.mkdirs()) throw IOException("${dest.name} klasörü oluşturulamadı")
        fun picked(e: ArcEntry) = paths.any { e.path == it || e.path.startsWith("$it/") }
        val total = list(f, password).filter { !it.isDir && picked(it) }.sumOf { it.size }.coerceAtLeast(1)
        var done = 0L
        val tops = HashMap<String, String>()
        visit(f, password, ::picked) { e, write ->
            val rel = if (base.isEmpty()) e.path else e.path.removePrefix("$base/")
            val top = rel.substringBefore('/')
            val out = File(dest, tops.getOrPut(top) { Ops.uniqueName(dest, top) } + rel.removePrefix(top))
            if (!Ops.isInside(out, dest)) throw IOException("Arşivde güvensiz yol var")
            if (e.isDir) out.mkdirs() else {
                out.parentFile?.mkdirs()
                out.outputStream().use(write)
                if (e.modified > 0) out.setLastModified(e.modified)
                done += e.size; progress((done.toFloat() / total).coerceAtMost(1f))
            }
        }
        progress(1f)
        return tops.size
    }
}
