package com.lexi.raf.data

import java.io.BufferedInputStream
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.URLEncoder
import java.util.concurrent.Executors
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.concurrent.thread

/**
 * Wi-Fi ile gönderme: seçilen [files] aynı ağdaki herhangi bir cihazın tarayıcısından indirilebilir.
 * Yalnız bu dosyalar açılır; adresteki gizli [token] olmadan hiçbir şey görünmez. Kapatılınca adres ölür.
 */
class SendShare(private val files: List<File>, val token: String, port: Int = 0) : Closeable {
    private val server = ServerSocket(port)
    val port: Int get() = server.localPort
    private val pool = Executors.newCachedThreadPool { r -> Thread(r, "raf-gonder").apply { isDaemon = true } }
    @Volatile private var open = true
    /** Tamamlanan indirme sayısı. */
    @Volatile var downloads = 0; private set

    init {
        thread(isDaemon = true, name = "raf-gonder-kabul") {
            while (open) {
                val s = try { server.accept() } catch (_: Exception) { break }
                pool.execute { runCatching { s.use(::handle) } }
            }
        }
    }

    override fun close() { open = false; runCatching { server.close() }; pool.shutdownNow() }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun readPath(i: InputStream): String? {
        val sb = StringBuilder()
        while (sb.length < 8192) {
            val c = i.read(); if (c < 0) return null
            sb.append(c.toChar())
            if (sb.endsWith("\r\n\r\n")) break
        }
        val first = sb.lineSequence().firstOrNull()?.split(' ') ?: return null
        if (first.size < 2 || first[0] != "GET") return null
        return first[1].substringBefore('?')
    }

    private fun send(o: OutputStream, code: Int, type: String, body: ByteArray) {
        o.write("HTTP/1.1 $code ${if (code == 200) "OK" else "Not Found"}\r\nContent-Type: $type\r\nContent-Length: ${body.size}\r\nConnection: close\r\nCache-Control: no-store\r\n\r\n".toByteArray())
        o.write(body); o.flush()
    }

    private fun handle(s: Socket) {
        s.soTimeout = 30_000
        val out = s.getOutputStream()
        val path = readPath(BufferedInputStream(s.getInputStream())) ?: return
        val parts = path.split('/').filter { it.isNotEmpty() }
        if (parts.firstOrNull() != token) return send(out, 404, "text/plain; charset=utf-8", "Bulunamadı".toByteArray())
        when {
            parts.size == 1 -> send(out, 200, "text/html; charset=utf-8", page().toByteArray())
            parts.size == 3 && parts[1] == "f" -> {
                val f = parts[2].toIntOrNull()?.let { files.getOrNull(it) }?.takeIf { it.isFile }
                    ?: return send(out, 404, "text/plain; charset=utf-8", "Bulunamadı".toByteArray())
                out.write("HTTP/1.1 200 OK\r\nContent-Type: application/octet-stream\r\nContent-Length: ${f.length()}\r\nContent-Disposition: attachment; filename*=UTF-8''${enc(f.name)}\r\nConnection: close\r\n\r\n".toByteArray())
                f.inputStream().use { it.copyTo(out, 256 * 1024) }
                out.flush(); downloads++
            }
            parts.size == 2 && parts[1] == "hepsi.zip" -> {
                out.write("HTTP/1.1 200 OK\r\nContent-Type: application/zip\r\nContent-Disposition: attachment; filename=\"Raf.zip\"\r\nConnection: close\r\n\r\n".toByteArray())
                ZipOutputStream(out).use { z ->
                    val used = HashSet<String>()
                    files.filter { it.isFile }.forEach { f ->
                        var n = f.name; var k = 2
                        while (!used.add(n)) n = "${f.nameWithoutExtension} ($k).${f.extension}".also { k++ }
                        z.putNextEntry(ZipEntry(n)); f.inputStream().use { it.copyTo(z, 256 * 1024) }; z.closeEntry()
                    }
                }
                downloads++
            }
            else -> send(out, 404, "text/plain; charset=utf-8", "Bulunamadı".toByteArray())
        }
    }

    private fun page(): String {
        val rows = files.withIndex().filter { it.value.isFile }.joinToString("") { (i, f) ->
            "<a class=\"r\" href=\"/$token/f/$i\"><b>↓</b><span>${esc(f.name)}</span><i>${esc(com.lexi.raf.sizeText(f.length()))}</i></a>"
        }
        val all = if (files.count { it.isFile } > 1) "<a class=\"z\" href=\"/$token/hepsi.zip\">Hepsini indir (ZIP)</a>" else ""
        return """<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Raf · Gelen dosyalar</title>
<style>body{margin:0;background:#F6F3EC;color:#1F1D1A;font:15px system-ui,sans-serif}main{max-width:640px;margin:0 auto;padding:32px 16px 60px}
h1{font:500 30px Georgia,serif;margin:0 0 4px}p{color:#6B665D;margin:0 0 20px}
.r{display:flex;gap:14px;align-items:center;padding:14px 16px;margin-bottom:6px;border-radius:18px;background:#FFFDF8;border:1px solid #E4DED2;color:#1F1D1A;text-decoration:none}
.r b{color:#A8492B;font-weight:400}.r span{flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.r i{color:#6B665D;font-style:normal;font-size:13px}
.z{display:block;text-align:center;margin:16px 0 0;padding:15px;border-radius:18px;background:#1F1D1A;color:#FFFDF8;font-weight:600;text-decoration:none}</style></head>
<body><main><h1>Raf</h1><p>Sana ${files.count { it.isFile }} dosya gönderildi. İndirmek için dokun.</p>$rows$all</main></body></html>"""
    }
}
