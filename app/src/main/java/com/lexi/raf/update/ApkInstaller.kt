package com.lexi.raf.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import java.io.File

/** Telefondaki bir APK dosyasını Android'in paket yükleyicisiyle kurar (onay penceresini sistem gösterir). */
object ApkInstaller {
    const val EXTRA = "raf_apk"
    private val main by lazy { Handler(Looper.getMainLooper()) }
    /** Kurulum sonucu: başarılı mı, değilse sistemin mesajı. */
    var listener: ((Boolean, String?) -> Unit)? = null

    data class Info(val label: String, val pkg: String, val version: String?, val installed: String?, val parts: Int = 1)

    /** Bölünmüş paketler: içinde birden çok APK olan ZIP (.apks, .xapk, .apkm). */
    val bundleExts = setOf("apks", "xapk", "apkm")
    fun isBundle(f: File) = f.extension.lowercase() in bundleExts

    private fun apkEntries(z: java.util.zip.ZipFile) =
        z.entries().asSequence().filter { !it.isDirectory && it.name.endsWith(".apk", true) }.toList()

    fun info(ctx: Context, apk: File): Info? {
        if (!isBundle(apk)) return infoOf(ctx, apk, 1)
        // Ana parçayı (base.apk ya da en büyük APK) geçici olarak çıkarıp okur
        return java.util.zip.ZipFile(apk).use { z ->
            val parts = apkEntries(z)
            val base = parts.firstOrNull { it.name.substringAfterLast('/').equals("base.apk", true) }
                ?: parts.filter { !it.name.contains("config.", true) && !it.name.contains("split_", true) }.maxByOrNull { it.size }
                ?: parts.maxByOrNull { it.size } ?: return null
            val tmp = File(ctx.cacheDir, "apk-bilgi.apk")
            z.getInputStream(base).use { i -> tmp.outputStream().use { i.copyTo(it) } }
            infoOf(ctx, tmp, parts.size).also { tmp.delete() }
        }
    }

    private fun infoOf(ctx: Context, apk: File, parts: Int): Info? {
        val pm = ctx.packageManager
        val pi = pm.getPackageArchiveInfo(apk.path, 0) ?: return null
        val ai = pi.applicationInfo ?: return null
        ai.sourceDir = apk.path; ai.publicSourceDir = apk.path
        val installed = runCatching { pm.getPackageInfo(pi.packageName, 0).versionName ?: "" }.getOrNull()
        return Info(ai.loadLabel(pm).toString(), pi.packageName, pi.versionName, installed, parts)
    }

    /** Bilinmeyen kaynaklardan yükleme izni var mı. */
    fun allowed(ctx: Context): Boolean = ctx.packageManager.canRequestPackageInstalls()

    fun install(ctx: Context, apk: File) {
        val pi = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        if (!isBundle(apk)) params.setSize(apk.length())
        val id = pi.createSession(params)
        pi.openSession(id).use { s ->
            if (isBundle(apk)) java.util.zip.ZipFile(apk).use { z ->
                val parts = apkEntries(z)
                if (parts.isEmpty()) throw java.io.IOException("Pakette APK bulunamadı")
                parts.forEachIndexed { i, e ->
                    z.getInputStream(e).use { input -> s.openWrite("parca$i.apk", 0, e.size).use { out -> input.copyTo(out); s.fsync(out) } }
                }
            } else apk.inputStream().use { input -> s.openWrite("paket.apk", 0, apk.length()).use { out -> input.copyTo(out); s.fsync(out) } }
            val intent = Intent(ctx, InstallReceiver::class.java).putExtra(EXTRA, true)
            s.commit(PendingIntent.getBroadcast(ctx, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE).intentSender)
        }
    }

    internal fun finished(ok: Boolean, msg: String?) { main.post { listener?.invoke(ok, msg) } }

}
