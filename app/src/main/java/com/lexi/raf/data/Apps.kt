package com.lexi.raf.data

import android.content.Context
import android.content.pm.ApplicationInfo
import java.io.File
import java.text.Collator

/** Yüklü bir uygulama. [split]: APK birden çok parçadan oluşuyor (yalnızca temel parça kaydedilebilir). */
data class AppInfo(val pkg: String, val label: String, val version: String, val apk: File, val size: Long, val split: Boolean)

/** Kullanıcının yüklediği uygulamalar (sistem uygulamaları hariç), ada göre sıralı. */
fun installedApps(ctx: Context): List<AppInfo> {
    val pm = ctx.packageManager
    val coll = Collator.getInstance(TR).apply { strength = Collator.PRIMARY }
    return pm.getInstalledApplications(0)
        .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && it.packageName != ctx.packageName }
        .mapNotNull { a ->
            runCatching {
                val apk = File(a.sourceDir)
                val splits = a.splitSourceDirs
                val total = apk.length() + (splits?.sumOf { File(it).length() } ?: 0L)
                AppInfo(a.packageName, pm.getApplicationLabel(a).toString(), pm.getPackageInfo(a.packageName, 0).versionName ?: "", apk, total, !splits.isNullOrEmpty())
            }.getOrNull()
        }
        .sortedWith { x, y -> coll.compare(x.label, y.label) }
}

/** Kaydedilecek APK için dosya adı: "Uygulama 1.2.3.apk" (yol karakterleri temizlenir). */
fun apkFileName(label: String, version: String): String =
    (label.trim() + if (version.isBlank()) "" else " ${version.trim()}").replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80) + ".apk"
