package com.lexi.raf.data

import android.content.Context
import android.provider.MediaStore
import java.io.File

/** Arama süzgeçleri (Claude Design · Arama). */
enum class Filter(val label: String) { ALL("Tümü"), DOCS("Belgeler"), IMAGES("Görseller"), VIDEOS("Videolar"), AUDIO("Ses") }

fun Filter.matches(name: String, mediaType: Int, isDir: Boolean): Boolean = when (this) {
    Filter.ALL -> true
    Filter.DOCS -> !isDir && categoryOf(name, mediaType, "") == Category.DOCS
    Filter.IMAGES -> mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
    Filter.VIDEOS -> mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
    Filter.AUDIO -> mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO
}

/** Türkçe/İngilizce karışık adlarda harf duyarsız karşılaştırma için: I, İ, ı -> i */
fun fold(s: String): String = s.replace('İ', 'i').replace('I', 'i').replace('ı', 'i').lowercase(java.util.Locale.ROOT)

/** LIKE için % ve _ karakterlerini kaçırır. */
fun likeEscape(q: String): String = q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

/**
 * Cihaz genelinde ada göre arama (sistemin dosya dizini üzerinden, hızlı).
 * Gizli öğeler ve Android/ klasörü ayarlara göre dışarıda bırakılır. En fazla [limit] sonuç.
 */
fun searchFiles(ctx: Context, query: String, filter: Filter, showHidden: Boolean, limit: Int = 300): List<Entry> {
    val q = query.trim()
    if (q.isEmpty() && filter == Filter.ALL) return emptyList()
    val uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
    val cols = arrayOf(
        MediaStore.Files.FileColumns.DATA, MediaStore.Files.FileColumns.DISPLAY_NAME,
        MediaStore.Files.FileColumns.SIZE, MediaStore.Files.FileColumns.MEDIA_TYPE,
        MediaStore.Files.FileColumns.DATE_MODIFIED, MediaStore.Files.FileColumns.MIME_TYPE,
    )
    val (sel, args) = if (q.isEmpty()) null to null
        else "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\'" to arrayOf("%${likeEscape(q)}%")
    val out = ArrayList<Entry>()
    runCatching {
        ctx.contentResolver.query(uri, cols, sel, args, "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC")?.use { c ->
            while (c.moveToNext() && out.size < limit) {
                val path = c.getString(0) ?: continue
                val name = c.getString(1) ?: path.substringAfterLast('/')
                if (!showHidden && (path.contains("/.") || name.startsWith("."))) continue
                if (path.contains("/Android/data/") || path.contains("/Android/obb/")) continue
                val isDir = c.getString(5) == null && File(path).isDirectory
                if (!filter.matches(name, c.getInt(3), isDir)) continue
                // SQLite LIKE Türkçe büyük/küçük harfi tam bilmez: son kontrol burada
                if (q.isNotEmpty() && !fold(name).contains(fold(q))) continue
                out += Entry(File(path), name, isDir, if (isDir) 0 else c.getLong(2), c.getLong(4) * 1000, 0)
            }
        }
    }
    return out
}
