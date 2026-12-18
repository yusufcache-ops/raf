package com.lexi.raf.data

import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale
import java.util.zip.ZipFile

/** Dosyaların içinde metin arama: düz metin, Office belgeleri (docx, xlsx, pptx, odt) ve PDF. */
object ContentSearch {
    val textExts = setOf("txt", "md", "log", "json", "xml", "csv", "ini", "conf", "cfg", "kt", "java", "py", "js", "html", "css", "sh", "yml", "yaml", "srt", "gradle", "properties")
    val officeExts = setOf("docx", "xlsx", "pptx", "odt", "ods", "odp")
    val allExts = textExts + officeExts + "pdf"

    private const val MAX_TEXT = 8L * 1024 * 1024
    private const val MAX_PDF = 40L * 1024 * 1024

    /** Akışta [needle] (önceden fold edilmiş) geçiyor mu; parça sınırına denk gelen eşleşmeler de yakalanır. */
    fun streamContains(input: InputStream, needle: String): Boolean {
        if (needle.isEmpty()) return false
        val r = InputStreamReader(input, Charsets.UTF_8)
        val buf = CharArray(32 * 1024)
        var tail = ""
        while (true) {
            val n = r.read(buf)
            if (n < 0) return false
            val chunk = tail + fold(String(buf, 0, n))
            if (chunk.contains(needle)) return true
            tail = chunk.takeLast(needle.length - 1)
        }
    }

    /** XML etiketlerini atıp metni arar (Office belgeleri sıkıştırılmış XML'dir). */
    private fun officeContains(f: File, needle: String): Boolean = ZipFile(f).use { z ->
        z.entries().asSequence().filter { it.name.endsWith(".xml") && !it.isDirectory && it.size in 1..MAX_TEXT }.any { e ->
            val text = z.getInputStream(e).use { it.readBytes() }.toString(Charsets.UTF_8).replace(Regex("<[^>]+>"), " ")
            fold(text).contains(needle)
        }
    }

    /** PDF metni yalnızca Android 15 ve sonrasında okunabilir. */
    private fun pdfContains(f: File, needle: String): Boolean {
        if (Build.VERSION.SDK_INT < 35 || f.length() > MAX_PDF) return false
        PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)).use { r ->
            for (i in 0 until r.pageCount) {
                val text = r.openPage(i).use { p -> p.textContents.joinToString(" ") { it.text } }
                if (fold(text).contains(needle)) return true
            }
        }
        return false
    }

    /** Dosyanın içinde [query] geçiyor mu. Okunamayan ya da desteklenmeyen dosyalar false döner. */
    fun contains(f: File, query: String): Boolean {
        val needle = fold(query.trim())
        if (needle.isEmpty()) return false
        return runCatching {
            when (f.extension.lowercase(Locale.ROOT)) {
                "pdf" -> pdfContains(f, needle)
                in officeExts -> officeContains(f, needle)
                in textExts -> f.length() <= MAX_TEXT && f.inputStream().use { streamContains(it, needle) }
                else -> false
            }
        }.getOrDefault(false)
    }
}
