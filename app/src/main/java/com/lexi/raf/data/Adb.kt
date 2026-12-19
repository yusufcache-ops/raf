package com.lexi.raf.data

import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import io.github.muntashirakon.adb.android.AdbMdns
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.X509v3CertificateBuilder
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.io.OutputStream
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Raf'ın içindeki kablosuz ADB: telefonun kendi "Kablosuz hata ayıklama"sına bağlanır ve
 * normal uygulamalara kapalı Android/data, Android/obb klasörlerindeki işleri ADB (shell) yetkisiyle yapar.
 * Bir kez eşleştirme kodu ister; sonra yalnız kablosuz hata ayıklamanın açık olması yeter.
 */
object Adb {
    enum class State { OFF, CONNECTING, ON }

    var state by mutableStateOf(State.OFF); private set
    var lastError by mutableStateOf<String?>(null); private set
    var paired by mutableStateOf(false); private set

    private var mgr: Manager? = null

    fun init(ctx: Context) {
        if (mgr != null) return
        mgr = Manager(ctx.applicationContext)
        paired = ctx.getSharedPreferences("adb", 0).getBoolean("paired", false)
    }

    /** Bu yol Android/data ya da Android/obb altında mı (normal yetkiyle açılamaz). */
    fun restricted(f: File): Boolean {
        val p = f.path
        return Regex("^/storage/emulated/\\d+/Android/(data|obb)(/.*)?$").matches(p)
    }

    /** Eşleştirme: Ayarlar'daki eşleştirme penceresi açıkken kodu ver; port mDNS ile bulunur. */
    fun pair(ctx: Context, code: String): Result<Unit> = runCatching {
        init(ctx)
        val (host, port) = discover(ctx, AdbMdns.SERVICE_TYPE_TLS_PAIRING, 15_000)
            ?: error("Eşleştirme penceresi bulunamadı. Ayarlar'da \"Eşleştirme koduyla eşle\" açık olmalı.")
        if (!mgr!!.pair(host, port, code.trim())) error("Kod kabul edilmedi")
        ctx.getSharedPreferences("adb", 0).edit().putBoolean("paired", true).apply()
        paired = true
    }

    /** Kablosuz hata ayıklamaya bağlanır (açık değilse hata verir). */
    fun connect(ctx: Context): Result<Unit> {
        init(ctx)
        if (mgr!!.isConnected) { state = State.ON; return Result.success(Unit) }
        state = State.CONNECTING; lastError = null
        return runCatching {
            val ok = try { mgr!!.autoConnect(ctx.applicationContext, 8_000) } catch (e: InterruptedException) {
                error("Kablosuz hata ayıklama kapalı ya da Wi-Fi'a bağlı değilsin")
            }
            if (!ok) error("Bağlanılamadı")
            state = State.ON
        }.onFailure { e ->
            state = State.OFF
            lastError = when (e) {
                is io.github.muntashirakon.adb.AdbPairingRequiredException -> { forgetPairing(ctx); "Önce eşleştirme gerekiyor" }
                else -> e.message ?: "Bağlanılamadı"
            }
        }
    }

    fun disconnect() { runCatching { mgr?.disconnect() }; state = State.OFF }

    private fun forgetPairing(ctx: Context) {
        ctx.getSharedPreferences("adb", 0).edit().putBoolean("paired", false).apply(); paired = false
    }

    private fun discover(ctx: Context, type: String, timeout: Long): Pair<String, Int>? {
        val host = AtomicReference<String?>(null); val port = AtomicInteger(-1); val latch = CountDownLatch(1)
        val m = AdbMdns(ctx.applicationContext, type) { h, p -> if (h != null) { host.set(h.hostAddress); port.set(p) }; latch.countDown() }
        m.start()
        try { latch.await(timeout, TimeUnit.MILLISECONDS) } finally { m.stop() }
        val h = host.get() ?: return null
        return h to port.get()
    }

    /** Kabuk komutu çalıştırır, çıktının tamamını döndürür. */
    fun sh(cmd: String): String {
        val m = mgr ?: error("ADB hazır değil")
        if (!m.isConnected) { state = State.OFF; error("ADB bağlantısı yok") }
        val buf = java.io.ByteArrayOutputStream()
        m.openStream("shell:$cmd").use { s -> drain(s, buf) }
        return buf.toString("UTF-8")
    }

    /** Komutun çıktısını bir akışa yazar (dosya okumak için). */
    fun pipe(cmd: String, out: OutputStream) {
        val m = mgr ?: error("ADB hazır değil")
        m.openStream("shell:$cmd").use { s -> drain(s, out) }
    }

    /** Akışı sonuna kadar okur. Kütüphane, karşı taraf kapatınca son okumada "Stream closed" atıyor: bu sonu demek. */
    private fun drain(s: io.github.muntashirakon.adb.AdbStream, out: OutputStream) {
        val input = s.openInputStream(); val b = ByteArray(256 * 1024)
        while (true) {
            val n = try { input.read(b) } catch (e: java.io.IOException) { if (s.isClosed) -1 else throw e }
            if (n < 0) break
            out.write(b, 0, n)
        }
    }

    /** Tek tırnaklı kabuk kaçışı. */
    fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"

    private class Manager(private val ctx: Context) : AbsAdbConnectionManager() {
        private val dir = File(ctx.filesDir, "adb").apply { mkdirs() }
        private var key: PrivateKey
        private var cert: Certificate

        init {
            api = Build.VERSION.SDK_INT
            val kf = File(dir, "anahtar.pk8"); val cf = File(dir, "sertifika.crt")
            if (kf.exists() && cf.exists()) {
                key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(kf.readBytes()))
                cert = cf.inputStream().use { CertificateFactory.getInstance("X.509").generateCertificate(it) }
            } else {
                val kp = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
                val name = X500Name("CN=Raf")
                val now = System.currentTimeMillis()
                val holder = X509v3CertificateBuilder(name, BigInteger.valueOf(now), Date(now - 86_400_000L), Date(now + 3650L * 86_400_000L), name,
                    org.bouncycastle.asn1.x509.SubjectPublicKeyInfo.getInstance(kp.public.encoded))
                    .build(JcaContentSignerBuilder("SHA256withRSA").build(kp.private))
                cert = JcaX509CertificateConverter().getCertificate(holder)
                key = kp.private
                kf.writeBytes(key.encoded); cf.writeBytes(cert.encoded)
            }
        }

        override fun getPrivateKey(): PrivateKey = key
        override fun getCertificate(): Certificate = cert
        override fun getDeviceName(): String = "Raf"
    }
}

/** Kısıtlı klasörlerde (Android/data, obb) dosya işleri: hepsi ADB kabuğuyla. */
object AdbFs {
    /** Klasör içeriği: tür, boyut, değişme zamanı, ad. */
    fun list(dir: File, showHidden: Boolean): List<Entry> {
        val out = Adb.sh("cd ${Adb.q(dir.path)} && for f in * .*; do [ \"\$f\" = . ] || [ \"\$f\" = .. ] || [ ! -e \"\$f\" ] || stat -c '%F|%s|%Y|%n' -- \"\$f\"; done 2>/dev/null")
        return out.lineSequence().mapNotNull { line ->
            val p = line.split('|', limit = 4)
            if (p.size < 4) return@mapNotNull null
            val name = p[3].trim()
            if (name.isEmpty() || (!showHidden && name.startsWith("."))) return@mapNotNull null
            val isDir = p[0].startsWith("directory")
            Entry(File(dir, name), name, isDir, if (isDir) 0 else p[1].toLongOrNull() ?: 0, (p[2].toLongOrNull() ?: 0) * 1000, -1)
        }.toList()
    }

    fun delete(fs: List<File>) { if (fs.isNotEmpty()) Adb.sh("rm -rf " + fs.joinToString(" ") { Adb.q(it.path) }) }
    fun rename(f: File, name: String) { Adb.sh("mv -n ${Adb.q(f.path)} ${Adb.q(File(f.parentFile, name).path)}") }
    fun mkdir(f: File) { Adb.sh("mkdir -p ${Adb.q(f.path)}") }
    /** Kopyala ya da taşı; hedefte aynı ad varsa atlanmaz, üzerine yazılmaz (-n). */
    fun transfer(fs: List<File>, dest: File, move: Boolean) {
        if (fs.isEmpty()) return
        val cmd = if (move) "mv -n" else "cp -rn"
        Adb.sh("$cmd " + fs.joinToString(" ") { Adb.q(it.path) } + " " + Adb.q(dest.path))
    }
    /** Dosyayı Raf'ın önbelleğine çeker (açmak, önizlemek, paylaşmak için). */
    fun fetch(ctx: Context, f: File): File {
        val dir = File(ctx.cacheDir, "adb").apply { mkdirs() }
        val out = File(dir, f.name)
        out.outputStream().use { Adb.pipe("cat ${Adb.q(f.path)}", it) }
        return out
    }
}
