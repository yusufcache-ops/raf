package com.lexi.raf.ui

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import com.lexi.raf.data.RandomSource
import com.lexi.raf.data.netError
import android.os.ParcelFileDescriptor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.thread
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lexi.raf.data.PreviewKind
import com.lexi.raf.data.extOf
import com.lexi.raf.data.previewKind
import com.lexi.raf.sizeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/** Dahili önizleme (Claude Design · Önizleme): resim, metin, video ve ses. */
@Composable
fun ViewerScreen(file: File, onBack: () -> Unit, onShare: () -> Unit, onOpenWith: () -> Unit) {
    val kind = previewKind(file.name)
    var failed by remember(file) { mutableStateOf(false) }
    val typeLabel = when (kind) {
        PreviewKind.IMAGE -> "Görsel"; PreviewKind.TEXT -> "Metin"; PreviewKind.VIDEO -> "Video"; PreviewKind.AUDIO -> "Ses"; PreviewKind.PDF -> "PDF"; null -> "Dosya"
    }
    Box(Modifier.fillMaxSize().background(C.bg).clickable(remember { MutableInteractionSource() }, null) {}) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoundButton(Ic.back, onBack)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(file.name, style = T.h2.copy(fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("$typeLabel · ${sizeText(file.length())}", style = T.small)
                }
                RoundButton(Ic.share, onShare)
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp).clipToBounds(), contentAlignment = Alignment.Center) {
                when {
                    failed || kind == null -> Fallback(file, onOpenWith)
                    kind == PreviewKind.IMAGE -> ImagePreview(file) { failed = true }
                    kind == PreviewKind.TEXT -> TextPreview(file) { failed = true }
                    kind == PreviewKind.VIDEO -> VideoPreview(file) { failed = true }
                    kind == PreviewKind.PDF -> PdfPreview(file) { failed = true }
                    else -> AudioPreview(file) { failed = true }
                }
            }
        }
    }
}

@Composable
private fun Fallback(file: File, onOpenWith: () -> Unit) {
    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        ExtCard(file, "Bu dosya önizlenemiyor")
        AccentButton("Birlikte aç", onOpenWith, height = 48.dp)
    }
}

@Composable
private fun ExtCard(file: File, note: String) {
    Column(
        Modifier.fillMaxWidth().aspectRatio(4f / 3f).glass(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Text(extOf(file.name), style = T.big.copy(fontSize = 48.sp, color = C.accent, letterSpacing = 1.9.sp))
        Text(note, style = T.small)
    }
}

private fun decode(file: File): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { d, info, _ ->
    d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    val m = maxOf(info.size.width, info.size.height)
    var s = 1
    while (m / s > 3000) s *= 2
    d.setTargetSampleSize(s)
}

/** Resim: iki parmakla yakınlaştırma, çift dokunuşla büyüt/sıfırla. */
@Composable
private fun ImagePreview(file: File, onError: () -> Unit) {
    var bmp by remember(file) { mutableStateOf<ImageBitmap?>(null) }
    var scale by remember(file) { mutableFloatStateOf(1f) }
    var offset by remember(file) { mutableStateOf(Offset.Zero) }
    LaunchedEffect(file) {
        val b = withContext(Dispatchers.IO) { runCatching { decode(file) }.getOrNull() }
        if (b == null) onError() else bmp = b.asImageBitmap()
    }
    val img = bmp
    if (img == null) Text("Yükleniyor…", style = T.small)
    else Image(
        img, contentDescription = file.name, contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
            .pointerInput(file) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 6f)
                    offset = if (scale == 1f) Offset.Zero else offset + pan
                }
            }
            .pointerInput(file) {
                detectTapGestures(onDoubleTap = { if (scale > 1f) { scale = 1f; offset = Offset.Zero } else scale = 2.5f })
            }
            .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
    )
}

/** Metin: dosyanın ilk 200 KB'ı, satır satır. */
@Composable
private fun TextPreview(file: File, onError: () -> Unit) {
    var lines by remember(file) { mutableStateOf<List<String>?>(null) }
    var cut by remember(file) { mutableStateOf(false) }
    LaunchedEffect(file) {
        val max = 200 * 1024
        val r = withContext(Dispatchers.IO) {
            runCatching {
                val buf = ByteArray(max)
                var n = 0
                file.inputStream().use { s -> while (n < max) { val k = s.read(buf, n, max - n); if (k < 0) break; n += k } }
                String(buf, 0, n, Charsets.UTF_8).lines()
            }.getOrNull()
        }
        if (r == null) onError() else { lines = r; cut = file.length() > max }
    }
    val ls = lines
    if (ls == null) Text("Yükleniyor…", style = T.small)
    else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp)) {
        items(ls) { Text(it.ifEmpty { " " }, style = T.small.copy(color = C.soft, lineHeight = 19.sp)) }
        if (cut) item { Text("Dosyanın yalnızca ilk kısmı gösteriliyor.", style = T.small, modifier = Modifier.padding(top = 16.dp)) }
    }
}

/** PDF: sayfalar alt alta, görünen sayfalar sırayla çizilir. */
@Composable
private fun PdfPreview(file: File, onError: () -> Unit) {
    var renderer by remember(file) { mutableStateOf<PdfRenderer?>(null) }
    val lock = remember(file) { Mutex() }
    val widthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.roundToPx() }.coerceIn(320, 1600)
    DisposableEffect(file) {
        val r = runCatching { PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)) }.getOrNull()
        if (r == null) onError() else renderer = r
        onDispose {
            renderer = null
            // Süren bir sayfa çizimi bitince kapat
            if (r != null) thread { runBlocking { lock.withLock { runCatching { r.close() } } } }
        }
    }
    val r = renderer ?: return
    val count = remember(r) { r.pageCount }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(count) { i ->
            var bmp by remember(file, i) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(file, i) {
                bmp = withContext(Dispatchers.IO) {
                    lock.withLock {
                        runCatching {
                            if (renderer == null) null else r.openPage(i).use { p ->
                                val h = (widthPx.toFloat() * p.height / p.width).toInt().coerceAtLeast(1)
                                val b = Bitmap.createBitmap(widthPx, h, Bitmap.Config.ARGB_8888)
                                b.eraseColor(android.graphics.Color.WHITE)
                                p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                b.asImageBitmap()
                            }
                        }.getOrNull()
                    }
                }
            }
            val b = bmp
            if (b == null) Box(Modifier.fillMaxWidth().aspectRatio(0.707f).background(C.glass), contentAlignment = Alignment.Center) { Text("Sayfa ${i + 1} / $count", style = T.small) }
            else Image(b, contentDescription = "Sayfa ${i + 1}", contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun timeText(ms: Int): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}

@Composable
private fun SeekBar(fraction: Float, modifier: Modifier, onSeek: (Float) -> Unit) {
    val seek by rememberUpdatedState(onSeek)
    Box(
        modifier.height(28.dp)
            .pointerInput(Unit) { detectTapGestures { seek((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> seek((change.position.x / size.width).coerceIn(0f, 1f)) } },
        contentAlignment = Alignment.Center,
    ) { Bar(listOf(fraction.coerceIn(0f, 1f) to C.accent), 4) }
}

@Composable
private fun MediaControls(pos: Int, duration: Int, playing: Boolean, onToggle: () -> Unit, onSeek: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(timeText(pos), style = T.small)
            SeekBar(if (duration > 0) pos.toFloat() / duration else 0f, Modifier.weight(1f), onSeek)
            Text(timeText(duration), style = T.small)
        }
        Box(Modifier.size(68.dp).background(C.accent, CircleShape).tap(34.dp, onToggle), contentAlignment = Alignment.Center) {
            Glyph(if (playing) "M8 5v14M16 5v14" else "M8 5l11 7-11 7z", C.onAccent, size = 28.dp, stroke = 2.2f)
        }
    }
}

@Composable
private fun VideoPreview(file: File, onError: () -> Unit) {
    var view by remember(file) { mutableStateOf<VideoView?>(null) }
    var playing by remember(file) { mutableStateOf(false) }
    var duration by remember(file) { mutableIntStateOf(0) }
    var pos by remember(file) { mutableIntStateOf(0) }
    LaunchedEffect(playing) { while (playing) { pos = view?.currentPosition ?: 0; delay(250) } }
    DisposableEffect(file) { onDispose { runCatching { view?.stopPlayback() } } }
    Column(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { c ->
                val v = VideoView(c)
                v.setVideoPath(file.path)
                v.setOnPreparedListener { duration = it.duration; v.start(); playing = true }
                v.setOnCompletionListener { playing = false; pos = duration }
                v.setOnErrorListener { _, _, _ -> onError(); true }
                view = v
                FrameLayout(c).apply {
                    addView(v, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER))
                }
            },
        )
        MediaControls(pos, duration, playing,
            onToggle = { view?.let { v -> if (v.isPlaying) { v.pause(); playing = false } else { v.start(); playing = true } } },
            onSeek = { f -> view?.seekTo((f * duration).toInt()); pos = (f * duration).toInt() })
    }
}

@Composable
private fun AudioPreview(file: File, onError: () -> Unit) {
    val mp = remember(file) { MediaPlayer() }
    var ready by remember(file) { mutableStateOf(false) }
    var playing by remember(file) { mutableStateOf(false) }
    var duration by remember(file) { mutableIntStateOf(0) }
    var pos by remember(file) { mutableIntStateOf(0) }
    DisposableEffect(file) {
        try {
            mp.setDataSource(file.path)
            mp.setOnPreparedListener { duration = it.duration; ready = true; it.start(); playing = true }
            mp.setOnCompletionListener { playing = false; pos = duration }
            mp.setOnErrorListener { _, _, _ -> onError(); true }
            mp.prepareAsync()
        } catch (_: Exception) { onError() }
        onDispose { runCatching { mp.release() } }
    }
    LaunchedEffect(playing) { while (playing) { pos = runCatching { mp.currentPosition }.getOrDefault(pos); delay(250) } }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
        ExtCard(file, if (ready) "Ses dosyası" else "Yükleniyor…")
        MediaControls(pos, duration, playing,
            onToggle = { if (ready) runCatching { if (mp.isPlaying) { mp.pause(); playing = false } else { mp.start(); playing = true } } },
            onSeek = { f -> if (ready) runCatching { mp.seekTo((f * duration).toInt()); pos = (f * duration).toInt() } })
    }
}

/** Ağdaki (SMB) video ve sesi indirmeden, doğrudan sunucudan oynatır. */
@Composable
fun StreamScreen(name: String, size: Long, video: Boolean, onBack: () -> Unit, open: () -> RandomSource) {
    val mp = remember { MediaPlayer() }
    var error by remember { mutableStateOf<String?>(null) }
    var ready by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var duration by remember { mutableIntStateOf(0) }
    var pos by remember { mutableIntStateOf(0) }
    var ratio by remember { mutableFloatStateOf(16f / 9f) }

    DisposableEffect(Unit) {
        var src: RandomSource? = null
        var disposed = false
        val worker = thread {
            try {
                val s = open()
                src = s
                if (disposed) return@thread
                mp.setDataSource(object : MediaDataSource() {
                    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int = s.readAt(position, buffer, offset, size)
                    override fun getSize(): Long = s.size
                    override fun close() {}
                })
                mp.setOnPreparedListener { duration = it.duration; ready = true; it.start(); playing = true }
                mp.setOnCompletionListener { playing = false; pos = duration }
                mp.setOnVideoSizeChangedListener { _, w, h -> if (w > 0 && h > 0) ratio = w.toFloat() / h }
                mp.setOnErrorListener { _, _, _ -> error = "Bu dosya oynatılamıyor"; true }
                mp.prepareAsync()
            } catch (e: Exception) {
                error = netError(e)
            }
        }
        onDispose {
            disposed = true
            thread { runCatching { worker.join(5000) }; runCatching { mp.release() }; runCatching { src?.close() } }
        }
    }
    LaunchedEffect(playing) { while (playing) { pos = runCatching { mp.currentPosition }.getOrDefault(pos); delay(250) } }

    Box(Modifier.fillMaxSize().background(C.bg).clickable(remember { MutableInteractionSource() }, null) {}) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoundButton(Ic.back, onBack)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, style = T.h2.copy(fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${if (video) "Video" else "Ses"} · ${sizeText(size)} · ağdan oynatılıyor", style = T.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val err = error
            if (err != null) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
                    ExtCard(File(name), "Oynatılamadı")
                    Text(err, style = T.small)
                }
            } else {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp, start = if (video) 0.dp else 20.dp, end = if (video) 0.dp else 20.dp), contentAlignment = Alignment.Center) {
                    if (video) {
                        val wide = ratio >= maxWidth.value / maxHeight.value.coerceAtLeast(1f)
                        AndroidView(
                            modifier = (if (wide) Modifier.fillMaxWidth() else Modifier.fillMaxHeight()).aspectRatio(ratio, matchHeightConstraintsFirst = !wide),
                            factory = { c ->
                                SurfaceView(c).apply {
                                    holder.addCallback(object : SurfaceHolder.Callback {
                                        override fun surfaceCreated(h: SurfaceHolder) { runCatching { mp.setDisplay(h) } }
                                        override fun surfaceChanged(h: SurfaceHolder, format: Int, width: Int, height: Int) {}
                                        override fun surfaceDestroyed(h: SurfaceHolder) { runCatching { mp.setDisplay(null) } }
                                    })
                                }
                            },
                        )
                        if (!ready) Text("Bağlanıyor…", style = T.small)
                    } else ExtCard(File(name), if (ready) "Ses dosyası" else "Bağlanıyor…")
                }
                MediaControls(pos, duration, playing,
                    onToggle = { if (ready) runCatching { if (mp.isPlaying) { mp.pause(); playing = false } else { mp.start(); playing = true } } },
                    onSeek = { f -> if (ready) runCatching { mp.seekTo((f * duration).toInt()); pos = (f * duration).toInt() } })
            }
        }
    }
}
