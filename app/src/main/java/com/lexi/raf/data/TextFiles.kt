package com.lexi.raf.data

import java.io.File
import java.io.IOException

/** Metin dosyalarını okuma ve güvenli kaydetme (düzenleyici için). */
object TextFiles {
    const val MAX_EDIT = 1024 * 1024L
    private const val PREVIEW = 200 * 1024

    /** [text] her zaman "\n" satır sonlu; [lineEnding] dosyanın asıl satır sonu, kaydederken geri konur. */
    data class Loaded(val text: String, val editable: Boolean, val lineEnding: String)

    fun load(f: File): Loaded {
        if (!f.isFile) throw IOException("Dosya bulunamadı")
        val editable = f.length() <= MAX_EDIT
        val bytes = if (editable) f.readBytes() else f.inputStream().use { s ->
            val buf = ByteArray(PREVIEW); var n = 0
            while (n < PREVIEW) { val k = s.read(buf, n, PREVIEW - n); if (k < 0) break; n += k }
            buf.copyOf(n)
        }
        // UTF-8 BOM'u ve satır sonlarını sadeleştir
        var raw = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        val crlf = raw.contains("\r\n")
        raw = raw.replace("\r\n", "\n")
        return Loaded(raw, editable, if (crlf) "\r\n" else "\n")
    }

    /**
     * Önce yanındaki geçici dosyaya yazar, sonra asıl dosyanın yerine koyar:
     * kayıt yarıda kesilirse asıl dosya bozulmaz.
     */
    fun save(f: File, text: String, lineEnding: String = "\n") {
        val dir = f.parentFile ?: throw IOException("Klasör bulunamadı")
        val content = if (lineEnding == "\n") text else text.replace("\n", lineEnding)
        val tmp = File(dir, ".raf-kayit-${System.nanoTime()}")
        try {
            tmp.writeText(content, Charsets.UTF_8)
            if (f.exists()) tmp.setLastModified(System.currentTimeMillis())
            if (!tmp.renameTo(f)) {
                // Bazı depolamalarda üzerine yeniden adlandırma çalışmaz: doğrudan yaz
                f.writeText(content, Charsets.UTF_8)
            }
        } finally {
            if (tmp.exists()) tmp.delete()
        }
    }

    /** Yeni boş metin dosyası; ad uzantısızsa ".txt" eklenir, aynı ad varsa "(2)" eki alır. */
    fun create(dir: File, name: String): File {
        val n = name.trim()
        require(n.isNotEmpty() && !n.contains('/')) { "Geçersiz ad" }
        val withExt = if (n.contains('.') && !n.endsWith(".")) n else "$n.txt"
        val f = File(dir, Ops.uniqueName(dir, withExt))
        if (!f.createNewFile()) throw IOException("Dosya oluşturulamadı")
        return f
    }
}
