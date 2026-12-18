package com.lexi.raf.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import java.io.File

/** Ses çalar: uygulamadan çıkınca da çalmaya devam eder; bildirimden duraklatılıp kapatılır. */
object Player {
    var file by mutableStateOf<File?>(null); private set
    var playing by mutableStateOf(false); private set
    var ready by mutableStateOf(false); private set
    var duration by mutableIntStateOf(0); private set
    var error by mutableStateOf<String?>(null); private set

    private var mp: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null

    fun position(): Int = runCatching { mp?.currentPosition ?: 0 }.getOrDefault(0)

    private fun audio(ctx: Context) = ctx.getSystemService(AudioManager::class.java)

    /** Başka bir ses (video, arama) başlayınca duraklar. */
    private fun requestFocus(ctx: Context): Boolean {
        val req = focus ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setOnAudioFocusChangeListener { if (it == AudioManager.AUDIOFOCUS_LOSS || it == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) pause() }
            .build().also { focus = it }
        return audio(ctx).requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    fun play(ctx: Context, f: File) {
        val app = ctx.applicationContext
        if (file?.path == f.path && mp != null) { if (!playing) resume(app); return }
        release()
        file = f; error = null; ready = false; duration = 0
        val p = MediaPlayer()
        mp = p
        try {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            p.setDataSource(f.path)
            p.setOnPreparedListener { duration = it.duration; ready = true; resume(app) }
            p.setOnCompletionListener { playing = false }
            p.setOnErrorListener { _, _, _ -> error = "Bu dosya çalınamıyor"; playing = false; true }
            p.prepareAsync()
            runCatching { app.startForegroundService(Intent(app, PlayerService::class.java)) }
        } catch (e: Exception) {
            error = "Bu dosya çalınamıyor"; release()
        }
    }

    fun resume(ctx: Context) {
        val p = mp ?: return
        if (!ready) return
        if (!requestFocus(ctx.applicationContext)) return
        runCatching { p.start(); playing = true }
    }

    fun pause() { runCatching { mp?.pause() }; playing = false }

    fun toggle(ctx: Context) { if (playing) pause() else resume(ctx) }

    fun seek(ms: Int) { runCatching { mp?.seekTo(ms) } }

    private fun release() {
        runCatching { mp?.release() }
        mp = null; playing = false; ready = false
    }

    fun stop(ctx: Context) {
        release(); file = null
        focus?.let { runCatching { audio(ctx.applicationContext).abandonAudioFocusRequest(it) } }
    }
}

/** Çalarken bildirimi gösterir (duraklat/sürdür, kapat); çalma bitince kendini kapatır. */
class PlayerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val nm by lazy { getSystemService(NotificationManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Müzik", NotificationManager.IMPORTANCE_LOW))
        scope.launch {
            delay(200)
            while (Player.file != null) { runCatching { nm.notify(ID, note()) }; delay(1000) }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACT_TOGGLE -> Player.toggle(this)
            ACT_STOP -> Player.stop(this)
        }
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(ID, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            else startForeground(ID, note())
        } catch (_: Exception) {
            stopSelf()
        }
        if (Player.file == null) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
        return START_NOT_STICKY
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    private fun action(act: String) = PendingIntent.getService(this, act.hashCode(), Intent(this, PlayerService::class.java).setAction(act), PendingIntent.FLAG_IMMUTABLE)

    private fun note(): Notification {
        val playing = Player.playing
        val toggle = Notification.Action.Builder(
            Icon.createWithResource(this, if (playing) R.drawable.ic_stat_pause else R.drawable.ic_stat_play),
            if (playing) "Duraklat" else "Sürdür", action(ACT_TOGGLE),
        ).build()
        val stop = Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_stat_close), "Kapat", action(ACT_STOP)).build()
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_raf)
            .setContentTitle(Player.file?.nameWithoutExtension ?: "Raf")
            .setContentText(if (playing) "Çalıyor" else "Duraklatıldı")
            .setOngoing(playing).setOnlyAlertOnce(true)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .setDeleteIntent(action(ACT_STOP))
            .addAction(toggle).addAction(stop)
            .setStyle(Notification.MediaStyle().setShowActionsInCompactView(0, 1))
            .build()
    }

    private companion object {
        const val CHANNEL = "muzik"; const val ID = 52
        const val ACT_TOGGLE = "com.lexi.raf.TOGGLE"; const val ACT_STOP = "com.lexi.raf.STOP"
    }
}
