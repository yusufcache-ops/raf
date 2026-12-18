package com.lexi.raf.data

import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/** Ana sayfadaki kategoriler: cihaz genelindeki dosya listeleri. */
enum class Category(val label: String, val folder: String) {
    DOCS("Belgeler", Environment.DIRECTORY_DOCUMENTS),
    IMAGES("Görseller", Environment.DIRECTORY_PICTURES),
    VIDEOS("Videolar", Environment.DIRECTORY_MOVIES),
    MUSIC("Müzik", Environment.DIRECTORY_MUSIC),
    DOWNLOADS("İndirilenler", Environment.DIRECTORY_DOWNLOADS),
    ARCHIVES("Arşivler", "Archives"),
}

data class MediaStats(val sizes: Map<Category, Long>, val recents: List<File>)

private val docExt = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "odt", "ods", "odp", "rtf", "csv", "md", "epub")
private val archiveExt = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "apk")

fun categoryOf(name: String, mediaType: Int, path: String): Category? {
    val ext = name.substringAfterLast('.', "").lowercase(TR)
    return when {
        mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE -> Category.IMAGES
        mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> Category.VIDEOS
        mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO -> Category.MUSIC
        ext in archiveExt -> Category.ARCHIVES
        ext in docExt -> Category.DOCS
        path.contains("/Download/") -> Category.DOWNLOADS
        else -> null
    }
}

/** Tek sorguyla kategori boyutları ve son değiştirilen 5 dosya. */
fun mediaStats(ctx: Context): MediaStats {
    val sizes = HashMap<Category, Long>()
    val recents = ArrayList<File>()
    val uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
    val cols = arrayOf(
        MediaStore.Files.FileColumns.DATA, MediaStore.Files.FileColumns.DISPLAY_NAME,
        MediaStore.Files.FileColumns.SIZE, MediaStore.Files.FileColumns.MEDIA_TYPE,
    )
    val sel = "${MediaStore.Files.FileColumns.MIME_TYPE} IS NOT NULL AND ${MediaStore.Files.FileColumns.SIZE} > 0"
    runCatching {
        ctx.contentResolver.query(uri, cols, sel, null, "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC")?.use { c ->
            while (c.moveToNext()) {
                val path = c.getString(0) ?: continue
                val name = c.getString(1) ?: path.substringAfterLast('/')
                val cat = categoryOf(name, c.getInt(3), path)
                if (cat != null) sizes[cat] = (sizes[cat] ?: 0L) + c.getLong(2)
                // İndirilenler klasördür: içindeki görsel/belge de orada sayılır
                if (cat != Category.DOWNLOADS && path.contains("/Download/")) sizes[Category.DOWNLOADS] = (sizes[Category.DOWNLOADS] ?: 0L) + c.getLong(2)
                if (recents.size < 5 && !name.startsWith(".") && !path.contains("/Android/")) recents += File(path)
            }
        }
    }
    return MediaStats(sizes, recents)
}
