package com.lexi.raf.data

import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import java.io.File
import java.security.MessageDigest
import java.util.Locale

/** Detay panelindeki ek bilgiler: klasör boyutu, resim ve medya bilgileri, SHA-256. */
object Props {
    data class FolderStats(val size: Long, val files: Int, val folders: Int)

    /** Klasörün tüm içeriği (alt klasörler dahil). Bağlantıları izlemez. */
    fun folderStats(dir: File): FolderStats {
        var size = 0L; var files = 0; var folders = 0
        val stack = ArrayDeque<File>().apply { add(dir) }
        while (stack.isNotEmpty()) {
            val d = stack.removeLast()
            d.listFiles()?.forEach { f ->
                if (f.isDirectory) { folders++; if (!java.nio.file.Files.isSymbolicLink(f.toPath())) stack.add(f) }
                else { files++; size += f.length() }
            }
        }
        return FolderStats(size, files, folders)
    }

    fun sha256(f: File, progress: (Float) -> Unit = {}): String {
        val md = MessageDigest.getInstance("SHA-256")
        val total = f.length().coerceAtLeast(1)
        var done = 0L
        f.inputStream().use { i ->
            val buf = ByteArray(256 * 1024)
            while (true) { val n = i.read(buf); if (n < 0) break; md.update(buf, 0, n); done += n; progress(done.toFloat() / total) }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun duration(ms: Long): String {
        val s = ms / 1000
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    }

    /** Resim, video ve ses dosyaları için çözünürlük, süre, çekim tarihi gibi bilgiler. Okunamazsa boş. */
    fun mediaFacts(f: File): List<Pair<String, String>> = runCatching {
        when (previewKind(f.name)) {
            PreviewKind.IMAGE -> {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.path, o)
                val out = ArrayList<Pair<String, String>>()
                if (o.outWidth > 0) out += "Çözünürlük" to "${o.outWidth} × ${o.outHeight}"
                runCatching {
                    val ex = ExifInterface(f.path)
                    ex.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)?.let { d ->
                        // "2026:08:14 18:32:05" -> "14.08.2026 18:32"
                        val p = d.split(' ', ':')
                        if (p.size >= 5) out += "Çekim tarihi" to "${p[2]}.${p[1]}.${p[0]} ${p[3]}:${p[4]}"
                    }
                    val cam = listOfNotNull(ex.getAttribute(ExifInterface.TAG_MAKE), ex.getAttribute(ExifInterface.TAG_MODEL))
                        .map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    if (cam.isNotEmpty()) out += "Kamera" to cam.joinToString(" ")
                }
                out
            }
            PreviewKind.VIDEO, PreviewKind.AUDIO -> {
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(f.path)
                    val out = ArrayList<Pair<String, String>>()
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { out += "Süre" to duration(it) }
                    val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    if (w != null && h != null) out += "Çözünürlük" to "$w × $h"
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.let { out += "Sanatçı" to it }
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.let { out += "Albüm" to it }
                    out
                } finally { runCatching { r.release() } }
            }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())
}

/** Yinelenen dosyalar ve boş klasörler. */
object Clean {
    private const val PART = 64 * 1024

    /** Dosyanın başından ve sonundan 64 KB: içerikleri farklı dosyaları tam okumadan ayırır. */
    private fun quickHash(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        java.io.RandomAccessFile(f, "r").use { r ->
            val len = r.length()
            val buf = ByteArray(PART)
            var n = r.read(buf, 0, minOf(PART.toLong(), len).toInt()); if (n > 0) md.update(buf, 0, n)
            if (len > PART * 2) { r.seek(len - PART); n = r.read(buf); if (n > 0) md.update(buf, 0, n) }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * İçeriği birebir aynı dosya grupları (boyut → hızlı özet → tam SHA-256), en çok yer kaplayan grup önce.
     * Her grubun ilk dosyası en eski olanıdır (asıl kopya sayılır).
     */
    fun duplicates(files: List<File>, progress: (Float) -> Unit = {}): List<List<File>> {
        val bySize = files.filter { it.isFile && it.length() > 0 }.groupBy { it.length() }.values.filter { it.size > 1 }
        val total = bySize.sumOf { it.size }.coerceAtLeast(1)
        var done = 0
        val out = ArrayList<List<File>>()
        for (group in bySize) {
            val byQuick = group.groupBy { runCatching { quickHash(it) }.getOrNull() }.filterKeys { it != null }.values.filter { it.size > 1 }
            for (g in byQuick) {
                val full = if (g[0].length() <= PART * 2L) listOf(g) else g.groupBy { runCatching { Props.sha256(it) }.getOrNull() }.filterKeys { it != null }.values.filter { it.size > 1 }
                full.forEach { same -> out += same.sortedWith(compareBy<File> { it.lastModified() }.thenBy { it.path.length }) }
            }
            done += group.size; progress(done.toFloat() / total)
        }
        progress(1f)
        return out.sortedByDescending { it[0].length() * (it.size - 1) }
    }

    /** İçinde hiç dosya olmayan klasörler (yalnızca boş alt klasörleri olanlar dahil); en üstteki boş klasörler döner. */
    fun emptyFolders(root: File): List<File> {
        val out = ArrayList<File>()
        // true: bu klasörde (alt klasörler dahil) dosya yok
        fun walk(d: File): Boolean {
            val kids = d.listFiles() ?: return false
            var empty = true
            val emptyKids = ArrayList<File>()
            for (k in kids) {
                if (k.isDirectory) {
                    if (k.name.startsWith(".") || java.nio.file.Files.isSymbolicLink(k.toPath())) { empty = false; continue }
                    if (d == root && k.name == "Android") { empty = false; continue }
                    if (walk(k)) emptyKids += k else empty = false
                } else empty = false
            }
            if (!empty || d == root) out += emptyKids
            return empty
        }
        walk(root)
        return out.sortedBy { it.path.lowercase(Locale.ROOT) }
    }

    /** Boş klasörleri siler; içine bu arada dosya gelmişse dokunmaz. Silinen sayısını döndürür. */
    fun deleteEmpty(dirs: List<File>): Int = dirs.count { d ->
        val stillEmpty = d.walkBottomUp().none { it.isFile }
        stillEmpty && d.walkBottomUp().all { it.delete() }
    }
}
