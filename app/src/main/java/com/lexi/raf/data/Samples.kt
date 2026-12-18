package com.lexi.raf.data

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.PI
import kotlin.math.sin

/**
 * Deneme dosyaları: uygulamanın özelliklerini denemek için tek klasörde metin, resim, PDF, ses,
 * Office belgesi ve arşivler (şifreli olanlar dahil). Hepsi kodla üretilir; RAR örnekleri uygulamayla gelir.
 */
object Samples {
    const val PASSWORD = "raf123"
    const val RAR_PASSWORD = "junrar"

    /** [rar] ve [rarEncrypted]: uygulamayla gelen örnek RAR dosyalarının içeriği (RAR açılabilir ama oluşturulamaz). */
    fun create(parent: File, rar: ByteArray?, rarEncrypted: ByteArray?): File {
        val root = File(parent, Ops.uniqueName(parent, "Raf Deneme"))
        if (!root.mkdirs()) throw java.io.IOException("Klasör oluşturulamadı")
        try {
            fill(root, rar, rarEncrypted)
        } catch (e: Exception) {
            root.deleteRecursively(); throw e
        }
        return root
    }

    private fun fill(root: File, rar: ByteArray?, rarEncrypted: ByteArray?) {
        fun f(path: String) = File(root, path).also { it.parentFile?.mkdirs() }

        f("BENİ OKU.txt").writeText(readme(rar != null))

        // Metin
        f("Metin/Alışveriş listesi.txt").writeText("Ekmek\nSüt\nYumurta\nZeytin\nPeynir\n")
        f("Metin/Windows notu.txt").writeText("Bu dosya Windows satır sonlarıyla (CRLF) yazıldı.\r\nDüzenleyip kaydedince satır sonları korunur.\r\n")
        f("Metin/ayarlar.json").writeText("{\n  \"tema\": \"koyu\",\n  \"dil\": \"tr\",\n  \"surum\": 1\n}\n")
        f("Metin/giderler.csv").writeText("Tarih;Açıklama;Tutar\n2026-12-01;Kira;0\n2026-12-05;Fatura;0\n")
        f("Metin/notlar.md").writeText("# Notlar\n\n- Raf ile oluşturuldu\n- **Kalın** ve *eğik* metin\n")
        f("Metin/Büyük günlük.log").writeText(buildString { var i = 1; while (length < 1_200_000) { append("Satır $i: deneme günlüğü kaydı\n"); i++ } })

        // Resimler (aynı klasörde birkaç tane: sağa sola kaydırarak geçişi dene)
        f("Resimler/Gün batımı.png").writeBytes(png(640, 400) { x, y -> grad(x, y, 640, 400, 0xFF7A59, 0x4B3C8F) })
        f("Resimler/Deniz.png").writeBytes(png(640, 400) { x, y -> grad(x, y, 640, 400, 0x4FC3F7, 0x0B3D91) })
        f("Resimler/Orman.png").writeBytes(png(400, 640) { x, y -> grad(x, y, 400, 640, 0x9CCC65, 0x1B5E20) })
        f("Resimler/Desen.png").writeBytes(png(512, 512) { x, y -> if ((x / 32 + y / 32) % 2 == 0) 0xB79CFF else 0x14101F })

        // Belgeler
        f("Belgeler/Deneme belgesi.pdf").writeBytes(pdf())
        f("Belgeler/Tablo.xlsx").writeBytes(xlsx(listOf(listOf("Ay", "Gelir", "Gider"), listOf("Ocak", "1200", "950"), listOf("Şubat", "1350.5", "1010"), listOf("Mart", "1100", "1200"))))
        f("Belgeler/Rapor.docx").writeBytes(docx("Yıllık rapor", "Bu Word belgesinin içinde zeytin kelimesi geçiyor. Arama'da \"Dosya içinde\" açıkken zeytin diye ara."))

        // Ses
        f("Ses/Deneme sesi.wav").writeBytes(wav(4.0))

        // Arşivler
        val zipped = File(root, "Arşivler").apply { mkdirs() }
        val inner = zipOf(mapOf("iç not.txt" to "İç içe arşivin içindeki not.".toByteArray()))
        File(zipped, "Arşiv.zip").writeBytes(zipOf(mapOf(
            "Belgeler/not.txt" to "Arşivin içindeki bir metin dosyası.\nDokununca çıkarmadan açılır.".toByteArray(),
            "Belgeler/ayar.json" to "{ \"ornek\": true }".toByteArray(),
            "Resimler/kare.png" to png(256, 256) { x, y -> grad(x, y, 256, 256, 0xB79CFF, 0x14101F) },
            "İç arşiv.zip" to inner,
        )))
        net.lingala.zip4j.ZipFile(File(zipped, "Şifreli.zip"), PASSWORD.toCharArray()).use { z ->
            val tmp = File(zipped, ".gizli-not.txt").apply { writeText("Şifreli ZIP'in içindeki gizli not.") }
            try {
                z.addFile(tmp, net.lingala.zip4j.model.ZipParameters().apply {
                    isEncryptFiles = true
                    encryptionMethod = net.lingala.zip4j.model.enums.EncryptionMethod.AES
                    fileNameInZip = "gizli not.txt"
                })
            } finally { tmp.delete() }
        }
        sevenZ(File(zipped, "Paket.7z"), null, mapOf("a.txt" to "7Z arşivinin içindeki dosya.", "alt klasör/b.txt" to "Alt klasördeki dosya."))
        sevenZ(File(zipped, "Şifreli.7z"), PASSWORD, mapOf("gizli.txt" to "Şifreli 7Z'nin içindeki dosya."))
        if (rar != null) File(zipped, "Örnek.rar").writeBytes(rar)
        if (rarEncrypted != null) File(zipped, "Şifreli.rar").writeBytes(rarEncrypted)

        // Temizlik denemesi: aynı içerikli iki dosya ve boş klasörler
        val dup = png(300, 300) { x, y -> grad(x, y, 300, 300, 0xFFC078, 0xF5A3D6) }
        f("Temizlik/foto.png").writeBytes(dup)
        f("Temizlik/foto kopya.png").writeBytes(dup)
        File(root, "Temizlik/Boş klasör/İçi de boş").mkdirs()
    }

    private fun readme(withRar: Boolean) = """
        Raf deneme dosyaları
        ====================

        Bu klasör Raf'ın özelliklerini denemen için oluşturuldu. İşin bitince klasörü silebilirsin.

        Metin/
          - Dokununca düzenleyicide açılır; değiştirip "Kaydet"e bas.
          - Windows notu.txt: satır sonları kaydedince korunur.
          - Büyük günlük.log: 1 MB'tan büyük, salt okunur açılır.

        Resimler/
          - Bir resmi aç, sağa sola kaydırarak diğerlerine geç; iki parmakla yakınlaştır.

        Belgeler/
          - Deneme belgesi.pdf: iki sayfa; kaydır, iki parmakla yakınlaştır.
          - Rapor.docx ve Tablo.xlsx uygulama içinde açılır.
          - Rapor.docx ve PDF'in içinde "zeytin" kelimesi var: Arama'da "Dosya içinde"yi açıp ara.

        Video/
          - Deneme videosu.mp4: 4 saniyelik video (telefonun video kodlayıcısıyla üretilir).

        Ses/
          - Deneme sesi.wav: çalarken uygulamadan çık, bildirimden duraklat.

        Arşivler/
          - Arşiv.zip: içinde klasörler, resim ve iç içe bir arşiv var. Dokun, içinde gez.
          - Paket.7z: 7Z arşivi.
          - Şifreli.zip ve Şifreli.7z: şifre $PASSWORD
        ${if (withRar) "  - Örnek.rar: RAR5 arşivi.\n          - Şifreli.rar: şifre $RAR_PASSWORD" else ""}

        Temizlik/
          - foto.png ve foto kopya.png aynı dosya; "Boş klasör" boş.
          - Depolama > Temizlik ile bulunur.
    """.trimIndent() + "\n"

    // ---- Üreticiler (Android'e bağımlı değil, testlerde de çalışır) ----

    private fun grad(x: Int, y: Int, w: Int, h: Int, a: Int, b: Int): Int {
        val t = (x.toFloat() / w + y.toFloat() / h) / 2f
        fun ch(s: Int) = (((a shr s) and 255) * (1 - t) + ((b shr s) and 255) * t).toInt().coerceIn(0, 255)
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** Basit PNG (24 bit renk). */
    fun png(w: Int, h: Int, rgb: (x: Int, y: Int) -> Int): ByteArray {
        val raw = ByteArray(h * (1 + w * 3))
        var i = 0
        for (y in 0 until h) {
            raw[i++] = 0
            for (x in 0 until w) { val c = rgb(x, y); raw[i++] = (c shr 16).toByte(); raw[i++] = (c shr 8).toByte(); raw[i++] = c.toByte() }
        }
        val def = Deflater(Deflater.BEST_SPEED); def.setInput(raw); def.finish()
        val z = ByteArrayOutputStream(); val buf = ByteArray(64 * 1024)
        while (!def.finished()) { val n = def.deflate(buf); z.write(buf, 0, n) }
        def.end()
        val out = ByteArrayOutputStream()
        val d = DataOutputStream(out)
        d.write(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10, 26, 10))
        fun chunk(type: String, data: ByteArray) {
            d.writeInt(data.size)
            val t = type.toByteArray(Charsets.US_ASCII)
            d.write(t); d.write(data)
            val crc = CRC32(); crc.update(t); crc.update(data); d.writeInt(crc.value.toInt())
        }
        val ihdr = ByteArrayOutputStream().also { DataOutputStream(it).apply { writeInt(w); writeInt(h); write(byteArrayOf(8, 2, 0, 0, 0)) } }.toByteArray()
        chunk("IHDR", ihdr); chunk("IDAT", z.toByteArray()); chunk("IEND", ByteArray(0))
        return out.toByteArray()
    }

    /** İki sayfalık basit PDF (aranabilir metinli). */
    fun pdf(): ByteArray {
        fun page(n: Int, lines: List<String>) = buildString {
            append("BT /F1 28 Tf 72 760 Td (Raf deneme belgesi - sayfa $n) Tj ET\n")
            lines.forEachIndexed { i, l -> append("BT /F1 14 Tf 72 ${700 - i * 22} Td ($l) Tj ET\n") }
            append("0.72 0.61 1 rg 72 300 451 120 re f\n")
        }
        val contents = listOf(
            page(1, listOf("Bu PDF Raf tarafindan olusturuldu.", "Iki parmakla yakinlastir, cift dokunusla buyut.", "Anahtar kelime: zeytin")),
            page(2, listOf("Ikinci sayfa.", "Asagi kaydirarak sayfalar arasinda gez.")),
        )
        val objs = ArrayList<String>()
        objs += "<< /Type /Catalog /Pages 2 0 R >>"
        objs += "<< /Type /Pages /Kids [3 0 R 4 0 R] /Count 2 >>"
        objs += "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 5 0 R /Resources << /Font << /F1 7 0 R >> >> >>"
        objs += "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 6 0 R /Resources << /Font << /F1 7 0 R >> >> >>"
        contents.forEach { objs += "<< /Length ${it.toByteArray(Charsets.ISO_8859_1).size} >>\nstream\n$it\nendstream" }
        objs += "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"
        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = ArrayList<Int>()
        objs.forEachIndexed { i, o -> offsets += sb.toString().toByteArray(Charsets.ISO_8859_1).size; sb.append("${i + 1} 0 obj\n$o\nendobj\n") }
        val xref = sb.toString().toByteArray(Charsets.ISO_8859_1).size
        sb.append("xref\n0 ${objs.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { sb.append("%010d 00000 n \n".format(it)) }
        sb.append("trailer\n<< /Size ${objs.size + 1} /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        return sb.toString().toByteArray(Charsets.ISO_8859_1)
    }

    /** Word'ün açabildiği en küçük .docx. */
    fun docx(title: String, body: String): ByteArray {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        return zipOf(mapOf(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>""".toByteArray(),
            "_rels/.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>""".toByteArray(),
            "word/document.xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:rPr><w:b/><w:sz w:val="36"/></w:rPr><w:t>${esc(title)}</w:t></w:r></w:p><w:p><w:r><w:t xml:space="preserve">${esc(body)}</w:t></w:r></w:p></w:body></w:document>""".toByteArray(),
        ))
    }

    /** Excel'in açabildiği en küçük .xlsx (tek sayfa; sayı görünenler sayı olarak yazılır). */
    fun xlsx(rows: List<List<String>>): ByteArray {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        fun col(i: Int) = ('A' + i).toString()
        val data = rows.mapIndexed { r, row ->
            "<row r=\"${r + 1}\">" + row.mapIndexed { c, v ->
                val ref = "${col(c)}${r + 1}"
                if (v.toDoubleOrNull() != null) "<c r=\"$ref\"><v>$v</v></c>" else "<c r=\"$ref\" t=\"inlineStr\"><is><t>${esc(v)}</t></is></c>"
            }.joinToString("") + "</row>"
        }.joinToString("")
        return zipOf(mapOf(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""".toByteArray(),
            "_rels/.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""".toByteArray(),
            "xl/workbook.xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Bütçe" sheetId="1" r:id="rId1"/></sheets></workbook>""".toByteArray(),
            "xl/_rels/workbook.xml.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""".toByteArray(),
            "xl/worksheets/sheet1.xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>$data</sheetData></worksheet>""".toByteArray(),
        ))
    }

    /** 16 bit mono WAV: yükselip alçalan kısa bir melodi. */
    fun wav(seconds: Double, rate: Int = 22050): ByteArray {
        val n = (seconds * rate).toInt()
        val notes = listOf(440.0, 554.37, 659.25, 880.0)
        val pcm = ByteArray(n * 2)
        for (i in 0 until n) {
            val t = i.toDouble() / rate
            val f = notes[((t * 2).toInt()) % notes.size]
            val env = minOf(1.0, (t % 0.5) * 20) * (1 - (t % 0.5) * 1.6).coerceAtLeast(0.0)
            val v = (sin(2 * PI * f * t) * env * 12000).toInt()
            pcm[2 * i] = v.toByte(); pcm[2 * i + 1] = (v shr 8).toByte()
        }
        val out = ByteArrayOutputStream()
        fun le32(v: Int) { out.write(v); out.write(v shr 8); out.write(v shr 16); out.write(v shr 24) }
        fun le16(v: Int) { out.write(v); out.write(v shr 8) }
        out.write("RIFF".toByteArray()); le32(36 + pcm.size); out.write("WAVEfmt ".toByteArray())
        le32(16); le16(1); le16(1); le32(rate); le32(rate * 2); le16(2); le16(16)
        out.write("data".toByteArray()); le32(pcm.size); out.write(pcm)
        return out.toByteArray()
    }

    fun zipOf(entries: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z -> entries.forEach { (name, data) -> z.putNextEntry(ZipEntry(name)); z.write(data); z.closeEntry() } }
        return out.toByteArray()
    }

    private fun sevenZ(f: File, password: String?, entries: Map<String, String>) {
        val o = if (password == null) org.apache.commons.compress.archivers.sevenz.SevenZOutputFile(f)
        else org.apache.commons.compress.archivers.sevenz.SevenZOutputFile(f, password.toCharArray())
        o.use {
            entries.forEach { (name, text) ->
                val e = org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry(); e.name = name
                it.putArchiveEntry(e); it.write(text.toByteArray()); it.closeArchiveEntry()
            }
        }
    }
}
