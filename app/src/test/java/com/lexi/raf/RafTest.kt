package com.lexi.raf

import com.lexi.raf.data.Arc
import com.lexi.raf.data.ArcPasswordException
import com.lexi.raf.data.Clash
import com.lexi.raf.data.ContentSearch
import com.lexi.raf.data.WebShare
import com.lexi.raf.data.Entry
import com.lexi.raf.data.Ops
import com.lexi.raf.data.Trash
import com.lexi.raf.data.PreviewKind
import com.lexi.raf.data.previewKind
import com.lexi.raf.data.FtpFs
import com.lexi.raf.data.NetAuthException
import com.lexi.raf.data.NetConn
import com.lexi.raf.data.NetOps
import com.lexi.raf.data.NetType
import com.lexi.raf.data.RemoteEntry
import com.lexi.raf.data.joinPath
import com.lexi.raf.data.netFromJson
import com.lexi.raf.data.netProblem
import com.lexi.raf.data.netToJson
import com.lexi.raf.data.sortRemote
import com.lexi.raf.data.uniqueIn
import org.mockftpserver.fake.FakeFtpServer
import org.mockftpserver.fake.UserAccount
import org.mockftpserver.fake.filesystem.DirectoryEntry
import org.mockftpserver.fake.filesystem.FileEntry
import org.mockftpserver.fake.filesystem.UnixFakeFileSystem
import com.lexi.raf.data.apkFileName
import com.lexi.raf.data.fold
import com.lexi.raf.data.likeEscape
import com.lexi.raf.data.Sort
import com.lexi.raf.data.Volume
import com.lexi.raf.data.crumbs
import com.lexi.raf.data.extOf
import com.lexi.raf.data.sortEntries
import com.lexi.raf.update.Updater
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RafTest {
    private fun release(tag: String, apk: Boolean = true, draft: Boolean = false) = """
        {"tag_name":"$tag","name":"Raf 0.1.7","body":"- Yeni özellik\n- Düzeltmeler","draft":$draft,"prerelease":false,
         "assets":[${if (apk) """{"name":"raf-7.apk","browser_download_url":"https://github.com/x/raf-7.apk","size":1234}""" else ""}]}
    """.trimIndent()

    @Test fun yeniSurumBulunur() {
        val i = Updater.parseRelease(release("build-7"), installedCode = 5)!!
        assertEquals(7, i.code); assertEquals("0.1.7", i.name); assertEquals(1234L, i.size)
        assertTrue(i.notes.startsWith("- Yeni özellik"))
    }

    @Test fun eskiVeyaEksikSurumAtlanir() {
        assertNull(Updater.parseRelease(release("build-7"), installedCode = 7))
        assertNull(Updater.parseRelease(release("build-9", apk = false), installedCode = 1))
        assertNull(Updater.parseRelease(release("build-9", draft = true), installedCode = 1))
        assertNull(Updater.parseRelease(release("v1.0"), installedCode = 1))
    }

    @Test fun boyutYazisi() {
        assertEquals("512 B", sizeText(512))
        assertEquals("1,5 KB", sizeText(1536))
        assertEquals("1 MB", sizeText(1024L * 1024))
        assertEquals("118 GB", sizeText(118L * 1024 * 1024 * 1024))
    }

    @Test fun uzantiRozeti() {
        assertEquals("PDF", extOf("Sözleşme_2026.pdf"))
        assertEquals("JPEG", extOf("foto.jpeg"))
        assertEquals("DOSYA", extOf("README"))
        assertEquals("DOSYA", extOf(".nomedia"))
    }

    private fun e(n: String, dir: Boolean = false, size: Long = 0, mod: Long = 0) = Entry(File("/x/$n"), n, dir, size, mod, 0)

    @Test fun siralamaKlasorlerOnce() {
        val list = listOf(e("zeta.txt", size = 5, mod = 3), e("Çanta", dir = true), e("alfa.pdf", size = 9, mod = 1), e("Belgeler", dir = true))
        assertEquals(listOf("Belgeler", "Çanta", "alfa.pdf", "zeta.txt"), sortEntries(list, Sort.NAME).map { it.name })
        assertEquals(listOf("alfa.pdf", "zeta.txt"), sortEntries(list, Sort.SIZE).filter { !it.isDir }.map { it.name })
        assertEquals(listOf("zeta.txt", "alfa.pdf"), sortEntries(list, Sort.DATE).filter { !it.isDir }.map { it.name })
    }

    @Test fun yolParcalari() {
        val vols = listOf(Volume("Dahili depolama", File("/storage/emulated/0"), 100, 50, false), Volume("SD kart", File("/storage/1A2B"), 10, 5, true))
        assertEquals(listOf("Dahili", "Documents", "Faturalar"), crumbs(File("/storage/emulated/0/Documents/Faturalar"), vols).map { it.label })
        assertEquals(listOf("SD kart", "DCIM"), crumbs(File("/storage/1A2B/DCIM"), vols).map { it.label })
        assertEquals(listOf("Dahili"), crumbs(File("/storage/emulated/0"), vols).map { it.label })
    }

    private fun tmp(): File = kotlin.io.path.createTempDirectory("raf").toFile()

    @Test fun benzersizAd() {
        val d = tmp()
        File(d, "Rapor.pdf").writeText("a"); File(d, "Rapor (2).pdf").writeText("b")
        assertEquals("Rapor (3).pdf", Ops.uniqueName(d, "Rapor.pdf"))
        assertEquals("Yeni.pdf", Ops.uniqueName(d, "Yeni.pdf"))
    }

    @Test fun kopyalaTasiCakisma() {
        val root = tmp(); val a = File(root, "a").apply { mkdirs() }; val b = File(root, "b").apply { mkdirs() }
        File(a, "x.txt").writeText("yeni"); File(a, "klasor/ic").mkdirs(); File(a, "klasor/ic/y.txt").writeText("y")
        File(b, "x.txt").writeText("eski")
        var last = 0f
        Ops.transfer(listOf(File(a, "x.txt"), File(a, "klasor")), b, move = false, clash = Clash.KEEP_BOTH) { last = it }
        assertEquals(1f, last)
        assertEquals("eski", File(b, "x.txt").readText()); assertEquals("yeni", File(b, "x (2).txt").readText())
        assertEquals("y", File(b, "klasor/ic/y.txt").readText())
        Ops.transfer(listOf(File(a, "x.txt")), b, move = true, clash = Clash.REPLACE) {}
        assertEquals("yeni", File(b, "x.txt").readText()); assertTrue(!File(a, "x.txt").exists())
        // aynı klasöre kopya: otomatik ek
        Ops.transfer(listOf(File(b, "x.txt")), b, move = false, clash = Clash.SKIP) {}
        assertTrue(File(b, "x (3).txt").exists())
        // kendi içine kopyalanamaz
        assertTrue(runCatching { Ops.transfer(listOf(b), File(b, "klasor"), false, Clash.SKIP) {} }.isFailure)
    }

    @Test fun zipCikar() {
        val root = tmp(); val src = File(root, "Proje").apply { mkdirs() }
        File(src, "a.txt").writeText("merhaba"); File(src, "alt").mkdirs(); File(src, "alt/b.txt").writeText("dünya")
        val z = File(root, "Proje.zip")
        Ops.zip(listOf(src), z) {}
        z.copyTo(File(root, "Kopya.zip"))
        val out = Ops.unzip(File(root, "Kopya.zip")) {}
        assertEquals("Kopya", out.name)
        assertEquals("merhaba", File(out, "Proje/a.txt").readText()); assertEquals("dünya", File(out, "Proje/alt/b.txt").readText())
    }

    @Test fun copVeGeriAl() {
        val root = tmp(); val f = File(root, "Belge.pdf").apply { writeText("x") }; val d = File(root, "Klasor").apply { mkdirs() }
        val ids = Trash.move(listOf(f, d), root)
        assertTrue(!f.exists() && !d.exists())
        assertEquals(2, Trash.restore(ids, root))
        assertTrue(f.exists() && d.isDirectory)
    }

    @Test fun onizlemeTuru() {
        assertEquals(PreviewKind.IMAGE, previewKind("IMG_2041.JPG"))
        assertEquals(PreviewKind.TEXT, previewKind("Notlar.txt"))
        assertEquals(PreviewKind.VIDEO, previewKind("Tatil.mp4"))
        assertEquals(PreviewKind.AUDIO, previewKind("ses.mp3"))
        assertEquals(PreviewKind.PDF, previewKind("Sözleşme.pdf")); assertNull(previewKind("README")); assertEquals(PreviewKind.OFFICE, previewKind("Tablo.xlsx"))
    }

    @Test fun apkAdi() {
        assertEquals("Raf 0.1.12.apk", apkFileName("Raf", "0.1.12"))
        assertEquals("A_B.apk", apkFileName("A/B", ""))
        val d = tmp(); val src = File(d, "base.apk").apply { writeText("apk") }
        assertEquals("apk", Ops.copyFile(src, File(d, "cikti"), "X 1.apk") {}.readText())
        assertEquals("X 1 (2).apk", Ops.copyFile(src, File(d, "cikti"), "X 1.apk") {}.name)
    }

    private fun fixture(name: String, dir: File): File =
        File(dir, name).apply { writeBytes(RafTest::class.java.getResourceAsStream("/$name")!!.readBytes()) }

    @Test fun rarVe7zCikar() {
        val root = tmp()
        // Örnek RAR dosyaları junrar projesinin test kaynaklarından (RAR4 ve RAR5)
        for (n in listOf("ornek-rar4.rar", "ornek-rar5.rar")) {
            val out = Ops.extract(fixture(n, root)) {}
            assertEquals(n.removeSuffix(".rar"), out.name)
            assertEquals("file1", File(out, "FILE1.TXT").readText().trim()); assertEquals("file2", File(out, "FILE2.TXT").readText().trim())
        }
        // Şifreli RAR (4 ve 5): şifresiz "şifre gerekli", yanlış şifre "tutmadı", doğru şifreyle açılır
        for (n in listOf("ornek-sifreli.rar", "ornek-sifreli5.rar")) {
            val rar = fixture(n, root)
            assertEquals(false, (runCatching { Ops.extract(rar) {} }.exceptionOrNull() as ArcPasswordException).wrong)
            assertEquals(true, (runCatching { Ops.extract(rar, "yanlis") {} }.exceptionOrNull() as ArcPasswordException).wrong)
            assertTrue(!File(root, n.removeSuffix(".rar")).exists()) // yarım kalan klasör temizlenir
            val out = Ops.extract(rar, "junrar") {}
            assertEquals("file1", File(out, "file1.txt").readText().trim())
        }

        val z = File(root, "Paket.7z")
        org.apache.commons.compress.archivers.sevenz.SevenZOutputFile(z).use { o ->
            for ((name, text) in listOf("a.txt" to "merhaba", "alt/b.txt" to "dünya")) {
                val e = org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry(); e.name = name
                o.putArchiveEntry(e); o.write(text.toByteArray()); o.closeArchiveEntry()
            }
        }
        var last = 0f
        val out = Ops.extract(z) { last = it }
        assertEquals(1f, last)
        assertEquals("merhaba", File(out, "a.txt").readText()); assertEquals("dünya", File(out, "alt/b.txt").readText())
        // Bozuk dosya: anlaşılır hata, klasör bırakmaz
        val bad = File(root, "Bozuk.rar").apply { writeText("rar değil") }
        assertTrue(runCatching { Ops.extract(bad) {} }.isFailure); assertTrue(!File(root, "Bozuk").exists())
    }

    @Test fun arsivIcindeGez() {
        val root = tmp(); val src = File(root, "Proje").apply { mkdirs() }
        File(src, "oku.txt").writeText("merhaba"); File(src, "resimler/tatil").mkdirs()
        File(src, "resimler/a.txt").writeText("a"); File(src, "resimler/tatil/b.txt").writeText("bb")
        val z = File(root, "Proje.zip"); Ops.zip(listOf(src), z) {}
        val all = Arc.list(z)
        assertEquals(listOf("Proje"), Arc.children(all, "").map { it.name })
        assertEquals(listOf("resimler", "oku.txt"), Arc.children(all, "Proje").map { it.name })
        assertEquals(listOf("tatil", "a.txt"), Arc.children(all, "Proje/resimler").map { it.name })
        assertEquals(2L, all.first { it.path == "Proje/resimler/tatil/b.txt" }.size)
        // Seçilenleri bulunduğu klasöre göre çıkar; var olanın üzerine yazma
        val dest = File(root, "hedef").apply { mkdirs() }; File(dest, "oku.txt").writeText("eski")
        var last = 0f
        assertEquals(2, Arc.extract(z, setOf("Proje/oku.txt", "Proje/resimler"), "Proje", dest) { last = it })
        assertEquals(1f, last)
        assertEquals("eski", File(dest, "oku.txt").readText()); assertEquals("merhaba", File(dest, "oku (2).txt").readText())
        assertEquals("bb", File(dest, "resimler/tatil/b.txt").readText()); assertEquals("a", File(dest, "resimler/a.txt").readText())
        // RAR ve 7Z listeleme
        assertEquals(listOf("FILE1.TXT", "FILE2.TXT"), Arc.children(Arc.list(fixture("ornek-rar5.rar", root)), "").map { it.name })
        assertTrue(runCatching { Arc.list(fixture("ornek-sifreli.rar", root)) }.exceptionOrNull() is ArcPasswordException)
        val s7 = File(root, "Paket.7z")
        org.apache.commons.compress.archivers.sevenz.SevenZOutputFile(s7).use { o ->
            for ((name, text) in listOf("a.txt" to "merhaba", "alt/b.txt" to "dünya")) {
                val e = org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry(); e.name = name
                o.putArchiveEntry(e); o.write(text.toByteArray()); o.closeArchiveEntry()
            }
        }
        assertEquals(listOf("alt", "a.txt"), Arc.children(Arc.list(s7), "").map { it.name })
        val d7 = File(root, "d7")
        assertEquals(1, Arc.extract(s7, setOf("alt/b.txt"), "alt", d7) {})
        assertEquals("dünya", File(d7, "b.txt").readText())
    }

    @Test fun sifreliZipVe7z() {
        val root = tmp(); val src = File(root, "gizli.txt").apply { writeText("çok gizli") }
        // Şifreli ZIP (AES) — zip4j ile oluşturulur
        val zip = File(root, "Kasa.zip")
        net.lingala.zip4j.ZipFile(zip, "parola".toCharArray()).use { z ->
            z.addFile(src, net.lingala.zip4j.model.ZipParameters().apply { isEncryptFiles = true; encryptionMethod = net.lingala.zip4j.model.enums.EncryptionMethod.AES })
        }
        // Şifreli 7Z (içerik şifreli)
        val s7 = File(root, "Kasa7.7z")
        org.apache.commons.compress.archivers.sevenz.SevenZOutputFile(s7, "parola".toCharArray()).use { o ->
            val e = org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry(); e.name = "gizli.txt"
            o.putArchiveEntry(e); o.write("çok gizli".toByteArray()); o.closeArchiveEntry()
        }
        for (a in listOf(zip, s7)) {
            val need = runCatching { Arc.extract(a, setOf("gizli.txt"), "", File(root, "c0-${a.name}")) {} }.exceptionOrNull()
            assertTrue("${a.name}: $need", need is ArcPasswordException && !need.wrong)
            val wrong = runCatching { Arc.extract(a, setOf("gizli.txt"), "", File(root, "c1-${a.name}"), "yanlis") {} }.exceptionOrNull()
            assertTrue("${a.name}: $wrong", wrong is ArcPasswordException && wrong.wrong)
            val out = File(root, "c2-${a.name}")
            assertEquals(1, Arc.extract(a, setOf("gizli.txt"), "", out, "parola") {})
            assertEquals("çok gizli", File(out, "gizli.txt").readText())
            assertEquals(listOf("gizli.txt"), Arc.children(Arc.list(a, "parola"), "").map { it.name })
        }
        // Şifresiz ZIP bundan etkilenmez
        val plain = File(root, "Acik.zip"); Ops.zip(listOf(src), plain) {}
        assertEquals("çok gizli", File(Ops.extract(plain) {}, "gizli.txt").readText())
    }

    @Test fun topluAdlandir() {
        val d = tmp()
        val files = listOf("b.jpg", "a.png", "Tatil 001.jpg", "klasor.v2").map { File(d, it) }
        files.take(3).forEach { it.writeText(it.name) }; files[3].mkdirs()
        val out = Ops.batchRename(files, "Tatil")
        assertEquals(listOf("Tatil 001.jpg", "Tatil 002.png", "Tatil 003.jpg", "Tatil 004"), out.map { it.name })
        assertEquals("b.jpg", File(d, "Tatil 001.jpg").readText()); assertEquals("Tatil 001.jpg", File(d, "Tatil 003.jpg").readText())
        assertTrue(File(d, "Tatil 004").isDirectory)
        // Hedef ad başka bir dosyaya aitse hiçbir şey değişmez
        val x = File(d, "x.txt").apply { writeText("x") }; File(d, "Yeni 001.txt").writeText("dokunma")
        assertTrue(runCatching { Ops.batchRename(listOf(x), "Yeni") }.isFailure)
        assertTrue(x.exists()); assertEquals("dokunma", File(d, "Yeni 001.txt").readText())
    }

    private fun http(method: String, url: String, body: ByteArray? = null): Pair<Int, String> {
        val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        c.requestMethod = method
        if (body != null) { c.doOutput = true; c.setFixedLengthStreamingMode(body.size); c.outputStream.use { it.write(body) } }
        val code = c.responseCode
        val text = (if (code < 400) c.inputStream else c.errorStream)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
        return code to text
    }

    @Test fun wifiPaylasim() {
        val root = tmp()
        File(root, "Belgeler").mkdirs(); File(root, "Belgeler/Türkçe not.txt").writeText("merhaba dünya")
        File(root, ".raf-cop").mkdirs(); File(root, ".raf-cop/gizli.txt").writeText("gizli")
        val secret = File(root.parentFile, "disarida-${System.nanoTime()}.txt").apply { writeText("dışarıda") }
        WebShare(root, "abc234").use { s ->
            val base = "http://127.0.0.1:${s.port}"
            // Anahtar yoksa ya da yanlışsa hiçbir şey görünmez
            assertEquals(404, http("GET", "$base/").first); assertEquals(404, http("GET", "$base/yanlis/b").first)
            val home = http("GET", "$base/abc234")
            assertEquals(200, home.first); assertTrue(home.second.contains("Belgeler")); assertTrue(!home.second.contains("raf-cop"))
            val list = http("GET", "$base/abc234/b/Belgeler")
            assertTrue(list.second.contains("Türkçe not.txt"))
            assertEquals(200 to "merhaba dünya", http("GET", "$base/abc234/d/Belgeler/T%C3%BCrk%C3%A7e%20not.txt"))
            // Gizli klasör ve kök dışına çıkış kapalı
            assertEquals(404, http("GET", "$base/abc234/d/.raf-cop/gizli.txt").first)
            assertEquals(404, http("GET", "$base/abc234/d/..%2F${secret.name}").first)
            assertEquals(404, http("GET", "$base/abc234/d/Belgeler/..%2F..%2F${secret.name}").first)
            // Yükleme: üzerine yazmaz, (2) eki alır
            val up = http("POST", "$base/abc234/u/Belgeler?name=T%C3%BCrk%C3%A7e%20not.txt", "yeni içerik".toByteArray())
            assertEquals(200 to "Türkçe not (2).txt", up)
            assertEquals("yeni içerik", File(root, "Belgeler/Türkçe not (2).txt").readText()); assertEquals("merhaba dünya", File(root, "Belgeler/Türkçe not.txt").readText())
            assertEquals(1, s.uploads)
            assertEquals(200, http("POST", "$base/abc234/u/Belgeler?name=..%2F..%2Fkacak.txt", "x".toByteArray()).first)
            assertTrue(File(root, "Belgeler/kacak.txt").exists() && !File(root.parentFile, "kacak.txt").exists())
        }
        secret.delete()
        assertEquals(6, WebShare.newToken().length)
    }

    @Test fun icerikArama() {
        val d = tmp()
        val t = File(d, "not.txt").apply { writeText("x".repeat(40000) + " Toplantı İSTANBUL'da yapılacak " + "y".repeat(100)) }
        assertTrue(ContentSearch.contains(t, "istanbul")); assertTrue(ContentSearch.contains(t, "TOPLANTI"))
        assertTrue(!ContentSearch.contains(t, "ankara"))
        // Parça sınırına denk gelen eşleşme
        assertTrue(ContentSearch.streamContains(("a".repeat(32 * 1024 - 3) + "kelime").byteInputStream(), "kelime"))
        // docx: sıkıştırılmış XML içinde, etiketler arasında
        val docx = File(d, "rapor.docx")
        java.util.zip.ZipOutputStream(docx.outputStream()).use { z ->
            z.putNextEntry(java.util.zip.ZipEntry("word/document.xml"))
            z.write("<w:document><w:p><w:r><w:t>Yıllık bütçe</w:t></w:r><w:r><w:t>raporu</w:t></w:r></w:p></w:document>".toByteArray()); z.closeEntry()
        }
        assertTrue(ContentSearch.contains(docx, "bütçe")); assertTrue(!ContentSearch.contains(docx, "w:document"))
        assertTrue(!ContentSearch.contains(File(d, "resim.jpg").apply { writeText("bütçe") }, "bütçe"))
    }

    @Test fun metinDuzenle() {
        val d = tmp()
        val f = File(d, "notlar.txt").apply { writeBytes("\uFEFFbir\r\niki\r\nüç".toByteArray()) }
        val l = com.lexi.raf.data.TextFiles.load(f)
        assertEquals("bir\niki\nüç", l.text); assertEquals("\r\n", l.lineEnding); assertTrue(l.editable)
        com.lexi.raf.data.TextFiles.save(f, l.text + "\ndört", l.lineEnding)
        assertEquals("bir\r\niki\r\nüç\r\ndört", f.readText())
        assertEquals(listOf("notlar.txt"), d.list()!!.toList()) // geçici dosya kalmaz
        val big = File(d, "buyuk.log").apply { writeText("x".repeat(1024 * 1024 + 10)) }
        val b = com.lexi.raf.data.TextFiles.load(big)
        assertTrue(!b.editable); assertEquals(200 * 1024, b.text.length)
        assertEquals("Yeni not.txt", com.lexi.raf.data.TextFiles.create(d, "Yeni not").name)
        assertEquals("Yeni not (2).txt", com.lexi.raf.data.TextFiles.create(d, "Yeni not.txt").name)
        assertEquals("ayar.json", com.lexi.raf.data.TextFiles.create(d, "ayar.json").name)
    }

    @Test fun ozelliklerVeTemizlik() {
        val root = tmp()
        File(root, "a/b").mkdirs(); File(root, "a/x.txt").writeText("12345"); File(root, "a/b/y.txt").writeText("123")
        assertEquals(com.lexi.raf.data.Props.FolderStats(8, 2, 1), com.lexi.raf.data.Props.folderStats(File(root, "a")))
        assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824", com.lexi.raf.data.Props.sha256(File(root, "a/x.txt").apply { writeText("hello") }))
        // Yinelenenler: aynı içerik (küçük ve büyük), aynı boyutlu farklı içerik
        val big = ByteArray(300_000) { (it % 97).toByte() }
        val d1 = File(root, "foto.jpg").apply { writeBytes(big); setLastModified(1_000_000) }
        val d2 = File(root, "a/foto kopya.jpg").apply { writeBytes(big); setLastModified(2_000_000) }
        val diff = File(root, "farkli.jpg").apply { writeBytes(big.copyOf().also { it[150_000] = 1 }) }
        val s1 = File(root, "not1.txt").apply { writeText("aynı") }; val s2 = File(root, "not2.txt").apply { writeText("aynı") }
        val groups = com.lexi.raf.data.Clean.duplicates(listOf(d2, diff, s1, d1, s2, File(root, "bos.txt").apply { writeText("") }, File(root, "bos2.txt").apply { writeText("") }))
        assertEquals(2, groups.size)
        assertEquals(listOf(d1, d2), groups[0]) // büyük grup önce, en eski asıl
        assertEquals(setOf(s1, s2), groups[1].toSet())
        // Boş klasörler: yalnızca boş alt klasörleri olan da boş sayılır; gizli ve Android dokunulmaz
        File(root, "bos1/ic/ic2").mkdirs(); File(root, "bos2").mkdirs(); File(root, ".gizli").mkdirs(); File(root, "Android/data").mkdirs()
        File(root, "dolu/bos3").mkdirs(); File(root, "dolu/f.txt").writeText("x")
        val empty = com.lexi.raf.data.Clean.emptyFolders(root).map { it.relativeTo(root).path }
        assertEquals(listOf("a/b".takeIf { false }, "bos1", "bos2", "dolu/bos3").filterNotNull(), empty)
        assertEquals(3, com.lexi.raf.data.Clean.deleteEmpty(com.lexi.raf.data.Clean.emptyFolders(root)))
        assertTrue(!File(root, "bos1").exists() && File(root, "dolu/f.txt").exists() && File(root, ".gizli").exists())
        // Taşınan öğeler bildirilir (favori/etiket takibi için)
        val moved = ArrayList<Pair<String, String>>()
        Ops.transfer(listOf(File(root, "dolu")), File(root, "a"), move = true, clash = Clash.KEEP_BOTH, onMoved = { x, y -> moved += x.name to y.parentFile!!.name }) {}
        assertEquals(listOf("dolu" to "a"), moved)
    }

    @Test fun denemeDosyalari() {
        val parent = tmp()
        val d = com.lexi.raf.data.Samples.create(parent, fixture("ornek-rar5.rar", tmp()).readBytes(), fixture("ornek-sifreli5.rar", tmp()).readBytes())
        assertEquals("Raf Deneme", d.name)
        assertEquals("Raf Deneme (2)", com.lexi.raf.data.Samples.create(parent, null, null).name)
        // Arşivler açılır, şifreliler doğru şifreyle
        assertEquals(listOf("Belgeler", "Resimler", "İç arşiv.zip"), Arc.children(Arc.list(File(d, "Arşivler/Arşiv.zip")), "").map { it.name })
        assertEquals(listOf("alt klasör", "a.txt"), Arc.children(Arc.list(File(d, "Arşivler/Paket.7z")), "").map { it.name })
        for (n in listOf("Şifreli.zip", "Şifreli.7z")) {
            val a = File(d, "Arşivler/$n")
            assertTrue(n, runCatching { Arc.extract(a, Arc.list(a, "raf123").map { it.path }.toSet(), "", File(d, "x-$n")) {} }.exceptionOrNull() is ArcPasswordException)
            assertEquals(1, Arc.extract(a, Arc.children(Arc.list(a, "raf123"), "").map { it.path }.toSet(), "", File(d, "y-$n"), "raf123") {})
        }
        assertEquals(listOf("file1.txt"), Arc.children(Arc.list(File(d, "Arşivler/Şifreli.rar"), "junrar"), "").map { it.name })
        // PNG ve WAV başlıkları, PDF yapısı, docx içerik araması, büyük günlük salt okunur, yinelenenler
        val png = File(d, "Resimler/Deniz.png").readBytes()
        assertEquals(0x89.toByte(), png[0]); assertEquals("IHDR", String(png, 12, 4)); assertEquals(640, java.nio.ByteBuffer.wrap(png, 16, 4).int)
        // PNG'nin piksel verisini çöz: ilk satırın ilk pikseli desenin lila rengi
        val desen = File(d, "Resimler/Desen.png").readBytes()
        val idatAt = (8 until desen.size - 4).first { String(desen, it, 4) == "IDAT" }
        val idatLen = java.nio.ByteBuffer.wrap(desen, idatAt - 4, 4).int
        val raw = java.util.zip.InflaterInputStream(desen.inputStream(idatAt + 4, idatLen)).readBytes()
        assertEquals(512 * (1 + 512 * 3), raw.size)
        assertEquals(listOf(0, 0xB7, 0x9C, 0xFF), (0..3).map { raw[it].toInt() and 255 })
        assertEquals("RIFF", String(File(d, "Ses/Deneme sesi.wav").readBytes(), 0, 4))
        val pdf = String(File(d, "Belgeler/Deneme belgesi.pdf").readBytes(), Charsets.ISO_8859_1)
        assertTrue(pdf.startsWith("%PDF-1.4") && pdf.trimEnd().endsWith("%%EOF") && pdf.contains("/Count 2"))
        val xrefAt = pdf.substringAfter("startxref\n").substringBefore("\n").toInt()
        assertTrue(pdf.substring(xrefAt).startsWith("xref"))
        // xref'teki her nesne konumu gerçekten "N 0 obj" ile başlar
        pdf.substring(xrefAt).lines().drop(3).takeWhile { it.endsWith(" n ") }.forEachIndexed { i, l -> assertTrue(pdf.substring(l.take(10).toInt()).startsWith("${i + 1} 0 obj")) }
        assertTrue(ContentSearch.contains(File(d, "Belgeler/Rapor.docx"), "zeytin"))
        assertTrue(!com.lexi.raf.data.TextFiles.load(File(d, "Metin/Büyük günlük.log")).editable)
        assertEquals("\r\n", com.lexi.raf.data.TextFiles.load(File(d, "Metin/Windows notu.txt")).lineEnding)
        assertEquals(1, com.lexi.raf.data.Clean.duplicates(File(d, "Temizlik").listFiles()!!.filter { it.isFile }).size)
        assertEquals(listOf("Boş klasör"), com.lexi.raf.data.Clean.emptyFolders(File(d, "Temizlik")).map { it.name })
        assertTrue(File(d, "BENİ OKU.txt").readText().contains("raf123"))
        assertTrue(File(d, "Arşivler").list()!!.none { it.startsWith(".") })
    }

    @Test fun officeOkuma() {
        val O = com.lexi.raf.data.Office
        val S = com.lexi.raf.data.Samples
        val d = tmp()
        // Word: başlık, kalın ve düz paragraf, tablo
        val docx = File(d, "a.docx").apply { writeBytes(S.zipOf(mapOf("word/document.xml" to """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>
            <w:p><w:pPr><w:pStyle w:val="Heading1"/></w:pPr><w:r><w:t>Giriş</w:t></w:r></w:p>
            <w:p><w:r><w:rPr><w:b/></w:rPr><w:t>Kalın satır</w:t></w:r></w:p>
            <w:p><w:r><w:t xml:space="preserve">Bir </w:t></w:r><w:r><w:t>iki</w:t></w:r><w:del><w:r><w:delText>silindi</w:delText></w:r></w:del></w:p>
            <w:tbl><w:tr><w:tc><w:p><w:r><w:t>A</w:t></w:r></w:p></w:tc><w:tc><w:p><w:r><w:t>B</w:t></w:r></w:p></w:tc></w:tr></w:tbl>
            </w:body></w:document>""".toByteArray()))) }
        assertEquals(listOf(
            com.lexi.raf.data.Office.Block.Heading("Giriş", 1),
            com.lexi.raf.data.Office.Block.Para("Kalın satır", true),
            com.lexi.raf.data.Office.Block.Para("Bir iki", false),
            com.lexi.raf.data.Office.Block.Table(null, listOf(listOf("A", "B"))),
        ), O.read(docx))
        // Excel: paylaşılan ve satır içi metin, sayılar, atlanan sütun
        val xlsx = File(d, "b.xlsx").apply { writeBytes(S.xlsx(listOf(listOf("Ay", "Gelir"), listOf("Ocak", "1350.5")))) }
        assertEquals(listOf(com.lexi.raf.data.Office.Block.Table("Bütçe", listOf(listOf("Ay", "Gelir"), listOf("Ocak", "1350,5")))), O.read(xlsx))
        assertEquals(2, O.colIndex("C12")); assertEquals(27, O.colIndex("AB3"))
        assertEquals("3,5", O.number("3.5000000000000004")); assertEquals("1200", O.number("1200"))
        // PowerPoint: başlık yer tutucusu ve metin
        val pptx = File(d, "c.pptx").apply { writeBytes(S.zipOf(mapOf(
            "ppt/slides/slide2.xml" to """<p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"><p:cSld><p:spTree><p:sp><p:nvSpPr><p:nvPr><p:ph type="title"/></p:nvPr></p:nvSpPr><p:txBody><a:p><a:r><a:t>İkinci</a:t></a:r></a:p></p:txBody></p:sp><p:sp><p:txBody><a:p><a:r><a:t>madde</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld></p:sld>""".toByteArray(),
            "ppt/slides/slide1.xml" to """<p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"><p:cSld><p:spTree><p:sp><p:txBody><a:p><a:r><a:t>Birinci</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld></p:sld>""".toByteArray(),
        ))) }
        assertEquals(listOf(com.lexi.raf.data.Office.Block.Slide(1, "Birinci", emptyList()), com.lexi.raf.data.Office.Block.Slide(2, "İkinci", listOf("madde"))), O.read(pptx))
        // OpenDocument metin: başlık, boşluk öğesi, liste
        val odt = File(d, "d.odt").apply { writeBytes(S.zipOf(mapOf("content.xml" to """<office:document-content xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0"><office:body><office:text>
            <text:h text:outline-level="2">Bölüm</text:h><text:p>a<text:s text:c="2"/>b</text:p><text:list><text:list-item><text:p>madde</text:p></text:list-item></text:list>
            </office:text></office:body></office:document-content>""".toByteArray()))) }
        assertEquals(listOf(com.lexi.raf.data.Office.Block.Heading("Bölüm", 2), com.lexi.raf.data.Office.Block.Para("a  b"), com.lexi.raf.data.Office.Block.Para("madde")), O.read(odt))
        assertEquals(com.lexi.raf.data.PreviewKind.OFFICE, previewKind("Rapor.docx")); assertNull(previewKind("Eski.doc"))
        assertTrue(runCatching { O.read(File(d, "bozuk.docx").apply { writeText("zip değil") }) }.isFailure)
    }

    @Test fun agYardimcilari() {
        assertEquals("a (2).txt", uniqueIn(setOf("a.txt"), "a.txt"))
        assertEquals("a (3).txt", uniqueIn(setOf("a.txt", "a (2).txt"), "a.txt"))
        assertEquals("b.txt", uniqueIn(setOf("a.txt"), "b.txt"))
        assertNull(netProblem(NetType.SMB, "192.168.1.10", "445", "Belgeler"))
        assertEquals("Paylaşım adı gerekli", netProblem(NetType.SMB, "192.168.1.10", "445", " "))
        assertNull(netProblem(NetType.FTP, "nas.local", "21", ""))
        assertEquals("Port 1 ile 65535 arasında olmalı", netProblem(NetType.FTP, "nas.local", "70000", ""))
        val c = NetConn("7", NetType.SMB, "Ev", "192.168.1.10", 445, "Belgeler", "yusuf", "gizli")
        val json = netToJson(c, "SIFRELI")
        assertTrue(!json.toString().contains("gizli"))
        assertEquals(c, netFromJson(json) { if (it == "SIFRELI") "gizli" else "" })
        assertEquals("SMB · 192.168.1.10/Belgeler", c.address)
        assertEquals(listOf("Zarf", "ağaç.txt", "bulut.txt"), sortRemote(listOf(RemoteEntry("bulut.txt", false, 1, 0), RemoteEntry("Zarf", true, 0, 0), RemoteEntry("ağaç.txt", false, 1, 0))).map { it.name })
    }

    @Test fun ftpListeIndirYukle() {
        val server = FakeFtpServer().apply {
            serverControlPort = 0
            addUserAccount(UserAccount("yusuf", "gizli", "/home/yusuf"))
            fileSystem = UnixFakeFileSystem().apply {
                add(DirectoryEntry("/home/yusuf")); add(DirectoryEntry("/home/yusuf/Belgeler"))
                add(FileEntry("/home/yusuf/not.txt", "merhaba")); add(FileEntry("/home/yusuf/Belgeler/rapor.txt", "rapor"))
            }
            start()
        }
        try {
            val conn = NetConn("1", NetType.FTP, "", "127.0.0.1", server.serverControlPort, "", "yusuf", "gizli")
            assertTrue(runCatching { FtpFs(conn.copy(pass = "yanlis")) }.exceptionOrNull() is NetAuthException)
            FtpFs(conn).use { fs ->
                assertEquals("home/yusuf", fs.home)
                assertEquals(listOf("Belgeler", "not.txt"), sortRemote(fs.list(fs.home)).map { it.name })
                val out = tmp()
                NetOps.download(fs, fs.home, fs.list(fs.home), out) {}
                assertEquals("merhaba", File(out, "not.txt").readText()); assertEquals("rapor", File(out, "Belgeler/rapor.txt").readText())
                // Yükleme var olanın üzerine yazmaz: "(2)" eki alır
                val src = tmp(); File(src, "not.txt").writeText("yeni"); File(src, "klasor").mkdirs(); File(src, "klasor/ic.txt").writeText("ic")
                NetOps.upload(fs, listOf(File(src, "not.txt"), File(src, "klasor")), fs.home) {}
                val names = fs.list(fs.home).map { it.name }.toSet()
                assertTrue(names.containsAll(listOf("not.txt", "not (2).txt", "klasor")))
                val back = tmp()
                NetOps.download(fs, fs.home, fs.list(fs.home).filter { it.name == "not (2).txt" || it.name == "klasor" || it.name == "not.txt" }, back) {}
                assertEquals("merhaba", File(back, "not.txt").readText())
                assertEquals("yeni", File(back, "not (2).txt").readText()); assertEquals("ic", File(back, "klasor/ic.txt").readText())
                // Yeniden adlandır, klasör aç, sil
                fs.rename(joinPath(fs.home, "not (2).txt"), joinPath(fs.home, "eski not.txt"))
                fs.mkdir(joinPath(fs.home, "Yeni klasör"))
                fs.delete(joinPath(fs.home, "klasor"), true)
                fs.delete(joinPath(fs.home, "not.txt"), false)
                assertEquals(listOf("Belgeler", "Yeni klasör", "eski not.txt"), sortRemote(fs.list(fs.home)).map { it.name })
            }
        } finally { server.stop() }
    }

    @Test fun aramaKatlama() {
        assertTrue(fold("IMG_2041.jpg").contains(fold("img")))
        assertTrue(fold("İstanbul.pdf").contains(fold("ist")))
        assertTrue(fold("Işık.txt").contains(fold("IŞIK")))
        assertEquals("50\\%\\_a", likeEscape("50%_a"))
    }

    @Test fun copListeVeKaliciSil() {
        val root = tmp()
        val a = File(root, "a.txt").apply { writeText("1") }; val b = File(root, "b.txt").apply { writeText("2") }
        Trash.move(listOf(a), root); Thread.sleep(5); Trash.move(listOf(b), root)
        val items = Trash.list(listOf(root))
        assertEquals(listOf("b.txt", "a.txt"), items.map { it.name })
        Trash.purge(listOf(items[0]))
        assertEquals(listOf("a.txt"), Trash.list(listOf(root)).map { it.name })
        Trash.purgeOld(listOf(root), now = System.currentTimeMillis() + 31L * 24 * 3600 * 1000)
        assertTrue(Trash.list(listOf(root)).isEmpty())
        assertEquals(0, Trash.dirFor(root).listFiles()!!.count { it.name != "index.json" && it.name != ".nomedia" })
    }
}
