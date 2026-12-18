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
 * Sistemin dosya dizininden (MediaStore) dosya listesi. Gizli öğeler ve Android/data ayarlara göre dışarıda kalır.
 * [accept] ad, medya türü, klasör mü ve yol ile son süzgeci uygular.
 */
fun queryFiles(
    ctx: Context, sel: String?, args: Array<String>?, order: String, showHidden: Boolean, limit: Int,
    accept: (name: String, mediaType: Int, isDir: Boolean, path: String) -> Boolean,
): List<Entry> {
    val uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
    val cols = arrayOf(
        MediaStore.Files.FileColumns.DATA, MediaStore.Files.FileColumns.DISPLAY_NAME,
        MediaStore.Files.FileColumns.SIZE, MediaStore.Files.FileColumns.MEDIA_TYPE,
        MediaStore.Files.FileColumns.DATE_MODIFIED, MediaStore.Files.FileColumns.MIME_TYPE,
    )
    val out = ArrayList<Entry>()
    runCatching {
        ctx.contentResolver.query(uri, cols, sel, args, order)?.use { c ->
            while (c.moveToNext() && out.size < limit) {
                val path = c.getString(0) ?: continue
                val name = c.getString(1) ?: path.substringAfterLast('/')
                if (!showHidden && (path.contains("/.") || name.startsWith("."))) continue
                if (path.contains("/Android/data/") || path.contains("/Android/obb/")) continue
                val isDir = c.getString(5) == null && File(path).isDirectory
                if (!accept(name, c.getInt(3), isDir, path)) continue
                out += Entry(File(path), name, isDir, if (isDir) 0 else c.getLong(2), c.getLong(4) * 1000, 0)
            }
        }
    }
    return out
}

private const val BY_DATE = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"

/** Cihaz genelinde ada göre arama. En fazla [limit] sonuç. */
fun searchFiles(ctx: Context, query: String, filter: Filter, showHidden: Boolean, limit: Int = 300): List<Entry> {
    val q = query.trim()
    if (q.isEmpty() && filter == Filter.ALL) return emptyList()
    val (sel, args) = if (q.isEmpty()) null to null
        else "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\'" to arrayOf("%${likeEscape(q)}%")
    return queryFiles(ctx, sel, args, BY_DATE, showHidden, limit) { name, type, isDir, _ ->
        // SQLite LIKE Türkçe büyük/küçük harfi tam bilmez: son kontrol burada
        filter.matches(name, type, isDir) && (q.isEmpty() || fold(name).contains(fold(q)))
    }
}

/** Bir kategorinin tüm dosyaları (cihaz genelinde). */
fun categoryFiles(ctx: Context, cat: Category, showHidden: Boolean, limit: Int = 2000): List<Entry> {
    val notDir = "${MediaStore.Files.FileColumns.MIME_TYPE} IS NOT NULL"
    return queryFiles(ctx, notDir, null, BY_DATE, showHidden, limit) { name, type, _, path ->
        if (cat == Category.DOWNLOADS) path.contains("/Download/") else categoryOf(name, type, path) == cat
    }
}

/** İçinde metin aranabilecek dosyalar (metin, Office, PDF), yeniden eskiye. */
fun contentCandidates(ctx: Context, showHidden: Boolean, limit: Int = 5000): List<Entry> =
    queryFiles(ctx, "${MediaStore.Files.FileColumns.MIME_TYPE} IS NOT NULL", null, BY_DATE, showHidden, limit) { name, _, _, _ ->
        name.substringAfterLast('.', "").lowercase(java.util.Locale.ROOT) in ContentSearch.allExts
    }

/** En büyük dosyalar. */
fun biggestFiles(ctx: Context, showHidden: Boolean, limit: Int = 10): List<Entry> =
    queryFiles(ctx, "${MediaStore.Files.FileColumns.MIME_TYPE} IS NOT NULL", null, "${MediaStore.Files.FileColumns.SIZE} DESC", showHidden, limit) { _, _, _, _ -> true }
