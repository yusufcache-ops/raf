package com.lexi.raf.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.ThumbnailUtils
import android.net.Uri
import android.util.LruCache
import android.util.Size
import android.webkit.MimeTypeMap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Listedeki küçük resimler: görsel ve videolarda dosyanın kendi önizlemesi, APK'da uygulamanın ikonu.
 * Diğer türlerde (ve bulunamazsa) Raf'ın kendi tür simgesi kalır.
 */
object Thumbs {
    enum class Kind { PHOTO, ICON }
    data class Thumb(val bmp: ImageBitmap, val kind: Kind)

    private val cache = object : LruCache<String, Thumb>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Thumb) = value.bmp.width * value.bmp.height * 4
    }
    private val misses = HashSet<String>()
    private val gate = Semaphore(3)

    private val imageExt = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
    private val videoExt = setOf("mp4", "mkv", "webm", "mov", "3gp", "avi")
    private val apkExt = setOf("apk")

    private fun key(f: File) = f.path + "|" + f.lastModified()

    fun cached(f: File): Thumb? = cache.get(key(f))

    /** Yalnız görsel, video ve APK için küçük resim aranır; diğer türlerde Raf'ın kendi tür simgesi kalır. */
    fun wants(f: File): Boolean = f.extension.lowercase().let { it in imageExt || it in videoExt || it in apkExt }

    suspend fun load(ctx: Context, f: File, px: Int): Thumb? {
        val k = key(f)
        cache.get(k)?.let { return it }
        synchronized(misses) { if (k in misses) return null }
        val ext = f.extension.lowercase()
        val t = gate.withPermit {
            withContext(Dispatchers.IO) {
                runCatching {
                    when (ext) {
                        in imageExt -> ThumbnailUtils.createImageThumbnail(f, Size(px, px), null).let { Thumb(it.asImageBitmap(), Kind.PHOTO) }
                        in videoExt -> ThumbnailUtils.createVideoThumbnail(f, Size(px, px), null).let { Thumb(it.asImageBitmap(), Kind.PHOTO) }
                        in apkExt -> apkIcon(ctx, f, px)?.let { Thumb(it, Kind.ICON) }
                        else -> null
                    }
                }.getOrNull()
            }
        }
        if (t != null) cache.put(k, t) else synchronized(misses) { misses += k }
        return t
    }

    private fun apkIcon(ctx: Context, f: File, px: Int): ImageBitmap? {
        val pm = ctx.packageManager
        val info = pm.getPackageArchiveInfo(f.path, 0) ?: return null
        val ai = info.applicationInfo ?: return null
        ai.sourceDir = f.path; ai.publicSourceDir = f.path
        return ai.loadIcon(pm)?.toBitmap(px)
    }

    private fun Drawable.toBitmap(px: Int): ImageBitmap {
        if (this is BitmapDrawable && bitmap != null) return Bitmap.createScaledBitmap(bitmap, px, px, true).asImageBitmap()
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        setBounds(0, 0, px, px); draw(c)
        return b.asImageBitmap()
    }
}

/** Dosyanın küçük resmi; yüklenene kadar (ya da yoksa) [fallback] gösterilir. */
@Composable
fun FileThumb(file: File, size: Dp, fallback: @Composable () -> Unit) {
    val ctx = LocalContext.current
    var t by remember(file.path) { mutableStateOf(Thumbs.cached(file)) }
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx() }
    LaunchedEffect(file.path) { if (t == null && Thumbs.wants(file)) t = Thumbs.load(ctx.applicationContext, file, px) }
    val th = t
    when {
        th == null -> fallback()
        th.kind == Thumbs.Kind.PHOTO -> Image(th.bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else -> Image(th.bmp, null, contentScale = ContentScale.Fit, modifier = Modifier.size(size * 0.72f))
    }
}
