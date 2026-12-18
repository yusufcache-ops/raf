package com.lexi.raf

import com.lexi.raf.data.NetConn
import com.lexi.raf.data.NetOps
import com.lexi.raf.data.NetType
import com.lexi.raf.data.SmbFs
import com.lexi.raf.data.netError
import com.lexi.raf.data.sortRemote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Gerçek bir Samba sunucusuna karşı (RAF_SMB_PORT verilirse) çalışır. */
class SmbLiveTest {
    private fun tmp(): File = kotlin.io.path.createTempDirectory("raf").toFile()

    @Test fun smbYukleListeleIndir() {
        val port = System.getenv("RAF_SMB_PORT")?.toIntOrNull()
        assumeTrue(port != null)
        val conn = NetConn("1", NetType.SMB, "", "127.0.0.1", port!!, "Belgeler", "yusuf", "gizli")

        assertEquals("Kullanıcı adı ya da şifre yanlış", netError(runCatching { SmbFs(conn.copy(pass = "yanlis")) }.exceptionOrNull()!!))
        assertEquals("Paylaşım bulunamadı: adını kontrol et", netError(runCatching { SmbFs(conn.copy(share = "Yok")) }.exceptionOrNull()!!))

        assertTrue("Belgeler" in com.lexi.raf.data.listShares(conn))

        SmbFs(conn).use { fs ->
            assertEquals("", fs.home)
            val src = tmp()
            File(src, "Türkçe not.txt").writeText("merhaba dünya"); File(src, "klasor/alt").mkdirs(); File(src, "klasor/alt/ic.bin").writeBytes(ByteArray(700_000) { (it % 251).toByte() })
            var last = 0f
            NetOps.upload(fs, listOf(File(src, "Türkçe not.txt"), File(src, "klasor")), "") { last = it }
            assertEquals(1f, last)
            assertEquals(listOf("klasor", "Türkçe not.txt"), sortRemote(fs.list("")).map { it.name })
            assertEquals(700_000L, fs.list("klasor/alt").single().size)
            // Aynı ad yeniden yüklenince üzerine yazılmaz
            File(src, "Türkçe not.txt").writeText("ikinci")
            NetOps.upload(fs, listOf(File(src, "Türkçe not.txt")), "") {}
            assertTrue(fs.list("").any { it.name == "Türkçe not (2).txt" })
            val out = tmp()
            NetOps.download(fs, "", fs.list(""), out) {}
            assertEquals("merhaba dünya", File(out, "Türkçe not.txt").readText())
            assertEquals("ikinci", File(out, "Türkçe not (2).txt").readText())
            assertTrue(File(src, "klasor/alt/ic.bin").readBytes().contentEquals(File(out, "klasor/alt/ic.bin").readBytes()))
            // Rastgele okuma (doğrudan oynatma bunu kullanır)
            fs.random("klasor/alt/ic.bin").use { r ->
                assertEquals(700_000L, r.size)
                val buf = ByteArray(1000)
                var n = 0
                while (n < 1000) { val k = r.readAt(654_321L + n, buf, n, 1000 - n); assertTrue(k > 0); n += k }
                assertTrue(buf.contentEquals(ByteArray(1000) { ((654_321 + it) % 251).toByte() }))
                assertEquals(-1, r.readAt(700_000L, buf, 0, 10))
            }
            // Yeniden adlandır, klasör aç, sil (dolu klasör dahil)
            fs.rename("Türkçe not (2).txt", "eski not.txt")
            fs.mkdir("Yeni klasör")
            fs.delete("klasor", true)
            fs.delete("Türkçe not.txt", false)
            assertEquals(listOf("Yeni klasör", "eski not.txt"), sortRemote(fs.list("")).map { it.name }.filter { !it.startsWith(".") })
        }
    }
}
