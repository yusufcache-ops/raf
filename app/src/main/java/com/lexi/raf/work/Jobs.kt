package com.lexi.raf.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lexi.raf.MainActivity
import com.lexi.raf.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Uzun dosya işlemleri (kopyala, taşı, sıkıştır…) burada çalışır: ekran kapansa ya da
 * uygulamadan çıkılsa da sürer. Bir saniyeden uzun süren işler için bildirimli servis açılır.
 */
object Jobs {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var text by mutableStateOf<String?>(null); private set
    var progress by mutableFloatStateOf(0f); private set
    val running get() = text != null
    @Volatile var appVisible = false
    @Volatile var lastError: String? = null; private set

    /** Aynı anda tek iş çalışır; meşgulse false döner. [done] ana iş parçacığında çağrılır. */
    fun run(ctx: Context, label: String, block: suspend ((Float) -> Unit) -> Unit, done: (Throwable?) -> Unit): Boolean {
        if (running) return false
        val app = ctx.applicationContext
        text = label; progress = 0f; lastError = null
        scope.launch(Dispatchers.Main) {
            delay(700)
            // Kısa işler için servis açılmaz; arka plandan servis başlatılamadığı için yalnızca uygulama görünürken
            if (running && appVisible) runCatching { app.startForegroundService(Intent(app, JobService::class.java)) }
        }
        scope.launch {
            var err: Throwable? = null
            try { block { p -> progress = p } } catch (e: Exception) { err = e }
            withContext(Dispatchers.Main) {
                lastError = err?.let { it.message ?: "bilinmeyen hata" }
                text = null
                done(err)
            }
        }
        return true
    }
}

/** İş sürerken ilerleme bildirimi gösterir; iş bitince kendini kapatır. */
class JobService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val nm by lazy { getSystemService(NotificationManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Dosya işlemleri", NotificationManager.IMPORTANCE_LOW))
        scope.launch {
            delay(100) // onStartCommand ön plana alsın
            while (Jobs.running) { runCatching { nm.notify(ID, progressNote()) }; delay(500) }
            stopForeground(STOP_FOREGROUND_REMOVE)
            if (!Jobs.appVisible) runCatching { nm.notify(ID + 1, doneNote()) }
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(ID, progressNote(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            else startForeground(ID, progressNote())
        } catch (_: Exception) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    private fun open(): PendingIntent =
        PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)

    private fun progressNote(): Notification = Notification.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat_raf)
        .setContentTitle(Jobs.text ?: "Raf")
        .setProgress(100, (Jobs.progress * 100).toInt().coerceIn(0, 100), false)
        .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open()).build()

    private fun doneNote(): Notification = Notification.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat_raf)
        .setContentTitle("Raf")
        .setContentText(Jobs.lastError?.let { "İşlem tamamlanamadı: $it" } ?: "İşlem tamamlandı")
        .setAutoCancel(true).setContentIntent(open()).build()

    private companion object { const val CHANNEL = "isler"; const val ID = 41 }
}
