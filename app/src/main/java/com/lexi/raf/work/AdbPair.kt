package com.lexi.raf.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.Notification
import com.lexi.raf.R
import com.lexi.raf.data.Adb
import kotlin.concurrent.thread

/**
 * Eşleştirme kodu bildirimden girilir: Ayarlar'daki eşleştirme penceresi, başka uygulamaya geçince kapandığı için
 * kod Raf'a geçmeden, bildirimdeki yanıt kutusuna yazılır.
 */
object AdbPair {
    private const val CHANNEL = "adb"
    private const val ID = 4401
    const val KEY = "kod"

    private fun channel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Kablosuz ADB eşleştirme", NotificationManager.IMPORTANCE_HIGH))
    }

    /** "Kodu buraya yaz" bildirimini gösterir. */
    fun ask(ctx: Context, text: String = "Ayarlar'da \"Eşleştirme koduyla eşle\"ye bas, çıkan 6 haneli kodu buraya yaz.") {
        channel(ctx)
        val input = RemoteInput.Builder(KEY).setLabel("Eşleştirme kodu").build()
        val pi = PendingIntent.getBroadcast(ctx, 1, Intent(ctx, AdbPairReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
        val action = Notification.Action.Builder(null, "Kodu yaz", pi).addRemoteInput(input).build()
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_raf)
            .setContentTitle("Raf · Kablosuz ADB eşleştirme")
            .setContentText(text).setStyle(Notification.BigTextStyle().bigText(text))
            .addAction(action).setOngoing(true).build()
        ctx.getSystemService(NotificationManager::class.java).notify(ID, n)
    }

    fun show(ctx: Context, text: String, done: Boolean) {
        channel(ctx)
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_raf)
            .setContentTitle("Raf · Kablosuz ADB").setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setOngoing(!done).build()
        ctx.getSystemService(NotificationManager::class.java).notify(ID, n)
    }

    fun cancel(ctx: Context) = ctx.getSystemService(NotificationManager::class.java).cancel(ID)
}

class AdbPairReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val code = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(AdbPair.KEY)?.toString()?.filter { it.isDigit() }.orEmpty()
        if (code.length < 6) { AdbPair.ask(ctx, "Kod 6 haneli olmalı. Tekrar yaz."); return }
        AdbPair.show(ctx, "Eşleştiriliyor…", false)
        val pending = goAsync()
        thread {
            val r = Adb.pair(ctx, code).mapCatching { Adb.connect(ctx).getOrThrow() }
            r.onSuccess { AdbPair.show(ctx, "Eşleşti ve bağlandı. Raf'a dönüp Android/data klasörünü açabilirsin.", true) }
                .onFailure { AdbPair.ask(ctx, "Olmadı: ${it.message ?: "bilinmeyen hata"}. Eşleştirme penceresini yeniden açıp yeni kodu yaz.") }
            pending.finish()
        }
    }
}
