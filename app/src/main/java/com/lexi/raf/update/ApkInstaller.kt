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

    data class Info(val label: String, val pkg: String, val version: String?, val installed: String?)

    fun info(ctx: Context, apk: File): Info? {
        val pm = ctx.packageManager
        val pi = pm.getPackageArchiveInfo(apk.path, 0) ?: return null
        val ai = pi.applicationInfo ?: return null
        ai.sourceDir = apk.path; ai.publicSourceDir = apk.path
        val installed = runCatching { pm.getPackageInfo(pi.packageName, 0).versionName ?: "" }.getOrNull()
        return Info(ai.loadLabel(pm).toString(), pi.packageName, pi.versionName, installed)
    }

    /** Bilinmeyen kaynaklardan yükleme izni var mı. */
    fun allowed(ctx: Context): Boolean = ctx.packageManager.canRequestPackageInstalls()

    fun install(ctx: Context, apk: File) {
        val pi = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setSize(apk.length())
        val id = pi.createSession(params)
        pi.openSession(id).use { s ->
            apk.inputStream().use { input -> s.openWrite("paket.apk", 0, apk.length()).use { out -> input.copyTo(out); s.fsync(out) } }
            val intent = Intent(ctx, InstallReceiver::class.java).putExtra(EXTRA, true)
            s.commit(PendingIntent.getBroadcast(ctx, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE).intentSender)
        }
    }

    internal fun finished(ok: Boolean, msg: String?) { main.post { listener?.invoke(ok, msg) } }

    @Suppress("unused") private fun unused(pm: PackageManager) = pm
}
