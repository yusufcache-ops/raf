package com.lexi.raf.data

import java.io.BufferedInputStream
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.Executors
import kotlin.concurrent.thread

/**
 * Wi-Fi ile paylaşım: [root] klasörünü aynı ağdaki bir tarayıcıya açan küçük bir web sunucusu.
 * Adresin içindeki gizli [token] olmadan hiçbir şey görünmez. Gezinme, indirme ve yükleme var; silme yok.
 * Adı nokta ile başlayan (gizli) öğeler listelenmez ve açılmaz.
 */
class WebShare(private val root: File, val token: String, port: Int = 0) : Closeable {
    private val server = ServerSocket(port)
    val port: Int get() = server.localPort
    private val pool = Executors.newCachedThreadPool { r -> Thread(r, "raf-paylasim").apply { isDaemon = true } }
    @Volatile private var open = true
    @Volatile var uploads = 0; private set

    init {
        thread(isDaemon = true, name = "raf-paylasim-kabul") {
            while (open) {
                val s = try { server.accept() } catch (_: Exception) { break }
                pool.execute { runCatching { s.use(::handle) } }
            }
        }
    }

    override fun close() { open = false; runCatching { server.close() }; pool.shutdownNow() }

    private class Req(val method: String, val path: String, val query: Map<String, String>, val headers: Map<String, String>)

    private fun dec(s: String) = URLDecoder.decode(s.replace("+", "%2B"), "UTF-8")
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun readRequest(i: InputStream): Req? {
        val sb = StringBuilder()
        var state = 0
        while (sb.length < 16 * 1024) {
            val c = i.read()
            if (c < 0) return null
            sb.append(c.toChar())
            state = when {
                c == '\r'.code && (state == 0 || state == 2) -> state + 1
                c == '\n'.code && (state == 1 || state == 3) -> state + 1
                else -> 0
            }
            if (state == 4) break
        }
        if (state != 4) return null
        val lines = sb.toString().split("\r\n")
        val first = lines[0].split(' ')
        if (first.size < 2) return null
        val raw = first[1]
        val q = raw.substringAfter('?', "").split('&').filter { it.contains('=') }.associate { dec(it.substringBefore('=')) to dec(it.substringAfter('=')) }
        val headers = lines.drop(1).filter { it.contains(':') }.associate { it.substringBefore(':').trim().lowercase() to it.substringAfter(':').trim() }
        return Req(first[0].uppercase(), raw.substringBefore('?'), q, headers)
    }

    private fun send(o: OutputStream, code: Int, type: String, body: ByteArray, extra: String = "") {
        val status = when (code) { 200 -> "OK"; 400 -> "Bad Request"; 404 -> "Not Found"; else -> "Error" }
        o.write("HTTP/1.1 $code $status\r\nContent-Type: $type\r\nContent-Length: ${body.size}\r\nConnection: close\r\nCache-Control: no-store\r\n$extra\r\n".toByteArray())
        o.write(body); o.flush()
    }
    private fun notFound(o: OutputStream) = send(o, 404, "text/plain; charset=utf-8", "Bulunamadı".toByteArray())

    /** Adresteki yolu [root] içindeki bir dosyaya çevirir; dışarı çıkan ya da gizli öğeye giden yollar null. */
    private fun resolve(segments: List<String>): File? {
        if (segments.any { it.isEmpty() || it.startsWith(".") || it.contains('/') || it.contains('\\') }) return null
        val f = segments.fold(root) { d, s -> File(d, s) }
        return if (Ops.isInside(f, root)) f else null
    }

    private fun handle(s: Socket) {
        s.soTimeout = 30_000
        val input = BufferedInputStream(s.getInputStream())
        val out = s.getOutputStream()
        val req = readRequest(input) ?: return
        val parts = req.path.split('/').filter { it.isNotEmpty() }.map { runCatching { dec(it) }.getOrDefault("") }
        if (parts.isEmpty() || parts[0] != token) return notFound(out)
        val action = parts.getOrNull(1) ?: "b"
        val target = resolve(parts.drop(2)) ?: return notFound(out)
        when {
            req.method == "GET" && action == "b" && target.isDirectory -> send(out, 200, "text/html; charset=utf-8", page(target, parts.drop(2)).toByteArray())
            req.method == "GET" && action == "d" && target.isFile -> {
                out.write("HTTP/1.1 200 OK\r\nContent-Type: application/octet-stream\r\nContent-Length: ${target.length()}\r\nContent-Disposition: attachment; filename*=UTF-8''${enc(target.name)}\r\nConnection: close\r\n\r\n".toByteArray())
                target.inputStream().use { it.copyTo(out, 256 * 1024) }
                out.flush()
            }
            req.method == "POST" && action == "u" && target.isDirectory -> {
                val len = req.headers["content-length"]?.toLongOrNull()
                val name = req.query["name"]?.substringAfterLast('/')?.substringAfterLast('\\')?.trim()?.trimStart('.')
                if (len == null || len < 0 || name.isNullOrEmpty()) return send(out, 400, "text/plain; charset=utf-8", "Eksik istek".toByteArray())
                val tmp = File(target, ".raf-yukleme-${System.nanoTime()}")
                try {
                    tmp.outputStream().use { o ->
                        val buf = ByteArray(256 * 1024)
                        var left = len
                        while (left > 0) {
                            val n = input.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                            if (n < 0) throw java.io.IOException("Bağlantı koptu")
                            o.write(buf, 0, n); left -= n
                        }
                    }
                    val dest = File(target, Ops.uniqueName(target, name))
                    if (!tmp.renameTo(dest)) throw java.io.IOException("Kaydedilemedi")
                    uploads++
                    send(out, 200, "text/plain; charset=utf-8", dest.name.toByteArray())
                } finally {
                    if (tmp.exists()) tmp.delete()
                }
            }
            else -> notFound(out)
        }
    }

    private fun page(dir: File, rel: List<String>): String {
        fun link(action: String, segs: List<String>) = "/$token/$action" + segs.joinToString("") { "/" + enc(it) }
        val items = (dir.listFiles() ?: emptyArray()).filter { !it.name.startsWith(".") }
            .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
        val crumbs = StringBuilder("<a href=\"${link("b", emptyList())}\">Depolama</a>")
        rel.forEachIndexed { i, s -> crumbs.append(" › <a href=\"${link("b", rel.take(i + 1))}\">${esc(s)}</a>") }
        val rows = items.joinToString("") { f ->
            if (f.isDirectory) "<a class=\"r\" href=\"${link("b", rel + f.name)}\"><b>▸</b><span>${esc(f.name)}</span><i>Klasör</i></a>"
            else "<a class=\"r\" href=\"${link("d", rel + f.name)}\"><b>↓</b><span>${esc(f.name)}</span><i>${esc(com.lexi.raf.sizeText(f.length()))}</i></a>"
        }
        return """<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Raf · ${esc(dir.name)}</title>
<style>body{margin:0;background:#F6F3EC;color:#1F1D1A;font:15px system-ui,sans-serif}main{max-width:760px;margin:0 auto;padding:32px 16px 60px}
h1{font:500 30px Georgia,serif;margin:0 0 6px}a{color:#A8492B;text-decoration:none}.c{color:#6B665D;margin-bottom:18px}
.r{display:flex;gap:14px;align-items:center;padding:13px 16px;margin-bottom:6px;border-radius:18px;background:#FFFDF8;border:1px solid #E4DED2;color:#1F1D1A}.r:hover{background:#EDE8DD}
.r b{width:22px;color:#A8492B;font-weight:400}.r span{flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.r i{color:#6B665D;font-style:normal;font-size:13px}
.u{margin:18px 0;padding:16px;border:1px dashed #D8D1C3;border-radius:18px;background:#FFFDF8}.u p{margin:10px 0 0;color:#6B665D;font-size:13px}
button{font:inherit;background:#1F1D1A;color:#FFFDF8;border:0;border-radius:16px;padding:11px 18px;font-weight:600;cursor:pointer}</style></head>
<body><main><h1>Raf</h1><div class="c">$crumbs</div>
<div class="u"><input id="f" type="file" multiple> <button id="g">Bu klasöre yükle</button><p id="s">Dosyaları seçip yükle. Aynı adda dosya varsa yeni dosya (2) eki alır.</p></div>
${if (items.isEmpty()) "<div class=\"c\">Bu klasör boş.</div>" else rows}
<script>
document.getElementById('g').onclick = async function () {
  var fs = document.getElementById('f').files, s = document.getElementById('s');
  if (!fs.length) { s.textContent = 'Önce dosya seç.'; return; }
  for (var i = 0; i < fs.length; i++) {
    s.textContent = 'Yükleniyor ' + (i + 1) + ' / ' + fs.length + ': ' + fs[i].name;
    var r = await fetch('${link("u", rel)}?name=' + encodeURIComponent(fs[i].name), { method: 'POST', body: fs[i] });
    if (!r.ok) { s.textContent = 'Yüklenemedi: ' + fs[i].name; return; }
  }
  location.reload();
};
</script></main></body></html>"""
    }

    companion object {
        /** Elle yazması kolay 6 karakterlik gizli anahtar (karışan 0/o, 1/l yok). */
        fun newToken(): String {
            val chars = "abcdefghjkmnpqrstuvwxyz23456789"
            val rnd = java.security.SecureRandom()
            return (1..6).map { chars[rnd.nextInt(chars.length)] }.joinToString("")
        }

        /** Telefonun yerel ağdaki IPv4 adresi (Wi-Fi ya da hotspot); yoksa null. */
        fun localIp(): String? = runCatching {
            NetworkInterface.getNetworkInterfaces().asSequence()
                .filter { it.isUp && !it.isLoopback }
                .sortedBy { if (it.name.startsWith("wlan") || it.name.startsWith("swlan") || it.name.startsWith("ap")) 0 else 1 }
                .flatMap { it.inetAddresses.asSequence() }
                .filterIsInstance<Inet4Address>().firstOrNull { it.isSiteLocalAddress }?.hostAddress
        }.getOrNull()
    }
}
