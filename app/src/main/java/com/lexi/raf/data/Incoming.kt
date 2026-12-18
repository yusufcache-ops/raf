package com.lexi.raf.data

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Uygulamanın nasıl açıldığı: normal, bir klasör kısayoluyla, başka uygulama için dosya seçmeye ya da gelen dosyayı kaydetmeye. */
sealed class Incoming {
    data class OpenDir(val path: String) : Incoming()
    data class Pick(val multiple: Boolean, val mimes: List<String>) : Incoming()
    data class Save(val uris: List<Uri>, val text: String?) : Incoming() {
        val count get() = if (uris.isEmpty() && text != null) 1 else uris.size
    }

    companion object {
        const val ACTION_OPEN_DIR = "com.lexi.raf.OPEN_DIR"
        const val EXTRA_DIR = "dir"

        @Suppress("DEPRECATION")
        fun from(i: Intent?): Incoming? = when (i?.action) {
            ACTION_OPEN_DIR -> i.getStringExtra(EXTRA_DIR)?.let { OpenDir(it) }
            Intent.ACTION_GET_CONTENT, Intent.ACTION_PICK -> Pick(
                i.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false),
                (i.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.toList() ?: listOfNotNull(i.type)).filter { it.isNotBlank() },
            )
            Intent.ACTION_SEND -> {
                val u = i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                val text = i.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
                if (u == null && text.isNullOrBlank()) null else Save(listOfNotNull(u), if (u == null) text else null)
            }
            Intent.ACTION_SEND_MULTIPLE -> i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.takeIf { it.isNotEmpty() }?.let { Save(it, null) }
            else -> null
        }
    }
}

/** Dosya türü istenen türlerden birine uyuyor mu (image/jpeg ya da tüm resimler gibi joker türler dahil). */
fun mimeMatches(name: String, wanted: List<String>): Boolean {
    if (wanted.isEmpty() || wanted.any { it == "*/*" || it == "*" }) return true
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: return false
    return wanted.any { w -> if (w.endsWith("/*")) mime.startsWith(w.removeSuffix("*")) else mime.equals(w, true) }
}

/** Başka uygulamadan gelen dosyaları ve metni [dest] klasörüne kaydeder; hiçbir dosyanın üzerine yazmaz. */
object Receive {
    fun displayName(cr: ContentResolver, u: Uri): String? = runCatching {
        cr.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull() ?: u.lastPathSegment?.substringAfterLast('/')

    fun size(cr: ContentResolver, u: Uri): Long = runCatching {
        cr.query(u, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L }
    }.getOrNull() ?: -1L

    /** Ad yoksa ya da güvensizse türünden bir ad üretir. */
    fun safeName(raw: String?, mime: String?, index: Int): String {
        val n = raw?.substringAfterLast('/')?.substringAfterLast('\\')?.trim()?.trimStart('.')
        if (!n.isNullOrEmpty()) return n
        val ext = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        return "Paylaşılan dosya ${index + 1}" + (ext?.let { ".$it" } ?: "")
    }

    fun save(cr: ContentResolver, s: Incoming.Save, dest: File, progress: (Float) -> Unit): List<File> {
        if (!dest.isDirectory) throw IOException("Klasör bulunamadı")
        val out = ArrayList<File>()
        if (s.uris.isEmpty() && s.text != null) {
            val stamp = SimpleDateFormat("yyyy-MM-dd HH.mm", TR).format(Date())
            val f = File(dest, Ops.uniqueName(dest, "Paylaşılan not $stamp.txt"))
            f.writeText(s.text, Charsets.UTF_8)
            progress(1f)
            return listOf(f)
        }
        val sizes = s.uris.map { size(cr, it) }
        val total = sizes.filter { it > 0 }.sum().coerceAtLeast(1)
        var done = 0L
        s.uris.forEachIndexed { i, u ->
            val f = File(dest, Ops.uniqueName(dest, safeName(displayName(cr, u), cr.getType(u), i)))
            try {
                val input = cr.openInputStream(u) ?: throw IOException("Dosya okunamadı")
                input.use { inp ->
                    f.outputStream().use { o ->
                        val buf = ByteArray(256 * 1024)
                        while (true) { val n = inp.read(buf); if (n < 0) break; o.write(buf, 0, n); done += n; progress((done.toFloat() / total).coerceAtMost(1f)) }
                    }
                }
            } catch (e: Exception) {
                f.delete(); throw if (e is IOException) e else IOException(e.message ?: "Dosya kaydedilemedi")
            }
            out += f
            if (sizes[i] <= 0) progress((i + 1f) / s.uris.size)
        }
        progress(1f)
        return out
    }
}
