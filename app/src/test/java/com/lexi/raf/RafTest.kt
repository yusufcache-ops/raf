package com.lexi.raf

import com.lexi.raf.data.Entry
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
}
