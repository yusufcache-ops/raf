package com.lexi.raf

import com.lexi.raf.data.Clash
import com.lexi.raf.data.Entry
import com.lexi.raf.data.Ops
import com.lexi.raf.data.Trash
import com.lexi.raf.data.PreviewKind
import com.lexi.raf.data.previewKind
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
        assertNull(previewKind("Sözleşme.pdf")); assertNull(previewKind("README"))
    }

    @Test fun apkAdi() {
        assertEquals("Raf 0.1.12.apk", apkFileName("Raf", "0.1.12"))
        assertEquals("A_B.apk", apkFileName("A/B", ""))
        val d = tmp(); val src = File(d, "base.apk").apply { writeText("apk") }
        assertEquals("apk", Ops.copyFile(src, File(d, "cikti"), "X 1.apk") {}.readText())
        assertEquals("X 1 (2).apk", Ops.copyFile(src, File(d, "cikti"), "X 1.apk") {}.name)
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
