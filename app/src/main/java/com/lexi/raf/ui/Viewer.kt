package com.lexi.raf.ui

import androidx.compose.foundation.layout.Spacer
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.view.Surface
import android.view.TextureView
import android.widget.ImageView
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import com.lexi.raf.work.Player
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

/** Dahili önizleme (Claude Design · Önizleme): resim, metin, video, ses ve PDF. [images]: aynı klasördeki resimler (kaydırarak geçiş). */
@Composable
fun ViewerScreen(file: File, images: List<File>, onBack: () -> Unit, onShare: (File) -> Unit, onOpenWith: (File) -> Unit, onSaved: () -> Unit) {
    val kind = previewKind(file.name)
    var failed by remember(file) { mutableStateOf(false) }
    var asText by remember(file) { mutableStateOf(false) }
    if (kind == PreviewKind.TEXT || asText) {
        TextEditor(file, onBack = { if (asText && kind != PreviewKind.TEXT) asText = false else onBack() }, onShare = { onShare(file) }, onSaved = onSaved)
        return
    }
    val gallery = kind == PreviewKind.IMAGE && images.size > 1 && images.any { it.path == file.path }
    val pager = if (gallery) rememberPagerState(initialPage = images.indexOfFirst { it.path == file.path }.coerceAtLeast(0)) { images.size } else null
    val cur = if (pager != null) images[pager.currentPage.coerceIn(0, images.lastIndex)] else file
    // Görsel denetimleri: %100–%300 arası %50 adımla yakınlaştırma
    var zoomNow by remember(file) { mutableFloatStateOf(1f) }
    var zoomCmd by remember(file) { mutableStateOf<Pair<Int, Float>?>(null) }
    var zoomSeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(pager?.currentPage) { zoomNow = 1f; zoomCmd = null }
    val scope = rememberCoroutineScope()
    val typeLabel = when (kind) {
        PreviewKind.IMAGE -> "Görsel"; PreviewKind.TEXT -> "Metin"; PreviewKind.VIDEO -> "Video"; PreviewKind.AUDIO -> "Ses"; PreviewKind.PDF -> "PDF"; PreviewKind.OFFICE -> "Belge"; null -> "Dosya"
    }
    Box(Modifier.fillMaxSize().background(C.bg).clickable(remember { MutableInteractionSource() }, null) {}) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoundButton(Ic.back, onBack)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(cur.name, style = T.h2.copy(fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(typeLabel, sizeText(cur.length()), pager?.let { "${it.currentPage + 1} / ${images.size}" }).joinToString(" · "),
                        style = T.small,
                    )
                }
                if (!failed && kind != null) RoundButton(Ic.openWith, { onOpenWith(cur) })
                RoundButton(Ic.share, { onShare(cur) })
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp).clipToBounds(), contentAlignment = Alignment.Center) {
                when {
                    failed || kind == null -> Fallback(file, { onOpenWith(file) }) { asText = true }
                    pager != null -> {
                        var zoomed by remember { mutableStateOf(false) }
                        HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !zoomed, beyondViewportPageCount = 1, key = { images[it].path }) { i ->
                            val here = i == pager.currentPage
                            ImagePreview(images[i], onZoom = { if (here) zoomed = it }, cmd = if (here) zoomCmd else null, onScale = { if (here) zoomNow = it }) {}
                        }
                    }
                    kind == PreviewKind.IMAGE -> ImagePreview(file, onZoom = {}, cmd = zoomCmd, onScale = { zoomNow = it }) { failed = true }
                    kind == PreviewKind.VIDEO -> VideoPreview(file) { failed = true }
                    kind == PreviewKind.PDF -> PdfPreview(file) { failed = true }
                    kind == PreviewKind.OFFICE -> OfficePreview(file) { failed = true }
                    else -> AudioPreview(file)
                }
            }
            if (kind == PreviewKind.IMAGE && !failed) Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (pager != null) {
                    RoundButton(Ic.back, { if (pager.currentPage > 0) scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } })
                    Text("${pager.currentPage + 1} / ${images.size}", style = T.small.copy(fontSize = 14.sp), modifier = Modifier.padding(horizontal = 4.dp))
                    RoundButton(Ic.chevron, { if (pager.currentPage < images.lastIndex) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } })
                }
                Spacer(Modifier.weight(1f))
                fun step(d: Float) { val z = ((Math.round(zoomNow * 2) / 2f) + d).coerceIn(1f, 3f); zoomSeq++; zoomCmd = zoomSeq to z }
                RoundButton("M5 12h14", { step(-0.5f) })
                Text("%${(zoomNow * 100).toInt()}", style = T.small.copy(fontSize = 14.sp), modifier = Modifier.padding(horizontal = 4.dp))
                RoundButton("M12 5v14M5 12h14", { step(0.5f) })
            }
        }
    }
}

@Composable
private fun Fallback(file: File, onOpenWith: () -> Unit, onAsText: () -> Unit) {
    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ExtCard(file, "Bu dosya önizlenemiyor")
        AccentButton("Birlikte aç", onOpenWith, height = 48.dp)
        Box(Modifier.height(48.dp).glass(16.dp).tap(16.dp, onAsText).padding(horizontal = 22.dp), contentAlignment = Alignment.Center) {
            Text("Metin olarak aç", style = T.bodyM)
        }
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

/**
 * İki parmakla yakınlaştırma; tek parmak yalnızca yakınlaştırılmışken kaydırır (aksi halde dokunuş
 * üstteki sayfa geçişine kalır). Çift dokunuş büyütür ya da sıfırlar.
 */
fun Modifier.zoomGestures(key: Any, scale: () -> Float, onChange: (zoom: Float, pan: Offset) -> Unit, onDoubleTap: () -> Unit): Modifier = this
    .pointerInput(key) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val ev = awaitPointerEvent()
                val fingers = ev.changes.count { it.pressed }
                if (fingers >= 2 || scale() > 1f) {
                    onChange(ev.calculateZoom(), ev.calculatePan())
                    ev.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (ev.changes.any { it.pressed })
        }
    }
    .pointerInput(key) { detectTapGestures(onDoubleTap = { onDoubleTap() }) }

/** Resim: iki parmakla yakınlaştırma, çift dokunuşla büyüt/sıfırla. */
@Composable
private fun ImagePreview(file: File, onZoom: (Boolean) -> Unit, cmd: Pair<Int, Float>? = null, onScale: (Float) -> Unit = {}, onError: () -> Unit) {
    var bmp by remember(file) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(file) { mutableStateOf(false) }
    var scale by remember(file) { mutableFloatStateOf(1f) }
    var offset by remember(file) { mutableStateOf(Offset.Zero) }
    LaunchedEffect(file) {
        val b = withContext(Dispatchers.IO) { runCatching { decode(file) }.getOrNull() }
        if (b == null) { failed = true; onError() } else bmp = b.asImageBitmap()
    }
    LaunchedEffect(scale > 1f) { onZoom(scale > 1f) }
    LaunchedEffect(scale) { onScale(scale) }
    // Alttaki eksi/artı düğmeleri: ortadan yakınlaştır
    LaunchedEffect(cmd) { val c = cmd ?: return@LaunchedEffect; scale = c.second; if (c.second == 1f) offset = Offset.Zero }
    val img = bmp
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        fun clamp(o: Offset, s: Float) = Offset(o.x.coerceIn(-w * (s - 1) / 2, w * (s - 1) / 2), o.y.coerceIn(-h * (s - 1) / 2, h * (s - 1) / 2))
        when {
            failed -> ExtCard(file, "Bu resim açılamadı")
            img == null -> Text("Yükleniyor…", style = T.small)
            file.extension.equals("gif", true) -> AndroidView(
                factory = { c ->
                    ImageView(c).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        runCatching {
                            val d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))
                            setImageDrawable(d); (d as? AnimatedImageDrawable)?.start()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
                    .zoomGestures(file, { scale }, { z, pan ->
                        val s = (scale * z).coerceIn(1f, 6f)
                        scale = s; offset = if (s == 1f) Offset.Zero else clamp(offset + pan, s)
                    }) { if (scale > 1f) { scale = 1f; offset = Offset.Zero } else scale = 2.5f }
                    .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
            )
            else -> Image(
                img, contentDescription = file.name, contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
                    .zoomGestures(file, { scale }, { z, pan ->
                        val s = (scale * z).coerceIn(1f, 6f)
                        scale = s; offset = if (s == 1f) Offset.Zero else clamp(offset + pan, s)
                    }) { if (scale > 1f) { scale = 1f; offset = Offset.Zero } else scale = 2.5f }
                    .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
            )
        }
    }
}


/** PDF: sayfalar alt alta, görünen sayfalar sırayla çizilir. */
@Composable
private fun PdfPreview(file: File, onError: () -> Unit) {
    var renderer by remember(file) { mutableStateOf<PdfRenderer?>(null) }
    val lock = remember(file) { Mutex() }
    // Yakınlaştırınca da okunur kalsın diye ekran genişliğinin 1,5 katında çizilir
    val widthPx = (with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.roundToPx() } * 3 / 2).coerceIn(480, 2000)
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
    var scale by remember(file) { mutableFloatStateOf(1f) }
    var dx by remember(file) { mutableFloatStateOf(0f) }
    val screenW = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    LazyColumn(
        Modifier.fillMaxSize()
            .zoomGestures(file, { scale }, { z, pan ->
                scale = (scale * z).coerceIn(1f, 4f)
                val lim = screenW * (scale - 1) / 2
                dx = if (scale == 1f) 0f else (dx + pan.x).coerceIn(-lim, lim)
            }) { if (scale > 1f) { scale = 1f; dx = 0f } else scale = 2f }
            .graphicsLayer { scaleX = scale; scaleY = scale; translationX = dx; transformOrigin = TransformOrigin(0.5f, 0f) },
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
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
        Box(Modifier.size(68.dp).background(C.ink, CircleShape).tap(34.dp, onToggle), contentAlignment = Alignment.Center) {
            Glyph(if (playing) "M8 5v14M16 5v14" else "M8 5l11 7-11 7z", C.onAccent, size = 28.dp, stroke = 2.2f)
        }
    }
}

/** Video yüzeyi: TextureView (Compose içinde her telefonda sorunsuz çizilir), en-boy oranı korunur. */
@Composable
fun VideoSurface(mp: MediaPlayer, ratio: Float, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val wide = ratio >= maxWidth.value / maxHeight.value.coerceAtLeast(1f)
        AndroidView(
            modifier = (if (wide) Modifier.fillMaxWidth() else Modifier.fillMaxHeight()).aspectRatio(ratio, matchHeightConstraintsFirst = !wide),
            factory = { c ->
                TextureView(c).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        var s: Surface? = null
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) { s = Surface(st); runCatching { mp.setSurface(s) } }
                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {}
                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean { runCatching { mp.setSurface(null) }; s?.release(); return true }
                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                    }
                }
            },
        )
    }
}

@Composable
private fun VideoPreview(file: File, onError: () -> Unit) {
    val mp = remember(file) { MediaPlayer() }
    var ready by remember(file) { mutableStateOf(false) }
    var playing by remember(file) { mutableStateOf(false) }
    var duration by remember(file) { mutableIntStateOf(0) }
    var pos by remember(file) { mutableIntStateOf(0) }
    var ratio by remember(file) { mutableFloatStateOf(16f / 9f) }
    DisposableEffect(file) {
        Player.pause() // arka plandaki müzik videonun sesine karışmasın
        try {
            mp.setDataSource(file.path)
            mp.setOnPreparedListener { duration = it.duration; ready = true; it.start(); playing = true }
            mp.setOnVideoSizeChangedListener { _, w, h -> if (w > 0 && h > 0) ratio = w.toFloat() / h }
            mp.setOnCompletionListener { playing = false; pos = duration }
            mp.setOnErrorListener { _, _, _ -> onError(); true }
            mp.prepareAsync()
        } catch (_: Exception) { onError() }
        onDispose { runCatching { mp.release() } }
    }
    LaunchedEffect(playing) { while (playing) { pos = runCatching { mp.currentPosition }.getOrDefault(pos); delay(250) } }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            VideoSurface(mp, ratio, Modifier.fillMaxSize())
            if (!ready) Text("Yükleniyor…", style = T.small)
        }
        MediaControls(pos, duration, playing,
            onToggle = { if (ready) runCatching { if (mp.isPlaying) { mp.pause(); playing = false } else { mp.start(); playing = true } } },
            onSeek = { f -> if (ready) runCatching { mp.seekTo((f * duration).toInt()); pos = (f * duration).toInt() } })
    }
}

@Composable
private fun AudioPreview(file: File) {
    val ctx = LocalContext.current
    LaunchedEffect(file) { Player.play(ctx, file) }
    val mine = Player.file?.path == file.path
    var pos by remember(file) { mutableIntStateOf(0) }
    LaunchedEffect(mine, Player.playing) { while (true) { if (mine) pos = Player.position(); delay(250) } }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
        ExtCard(file, when { Player.error != null && mine -> Player.error!!; mine && Player.ready -> "Ses dosyası"; else -> "Yükleniyor…" })
        val dur = if (mine) Player.duration else 0
        MediaControls(pos, dur, mine && Player.playing,
            onToggle = { if (mine) Player.toggle(ctx) else Player.play(ctx, file) },
            onSeek = { f -> if (mine && Player.ready) { Player.seek((f * dur).toInt()); pos = (f * dur).toInt() } })
        Text("Uygulamadan çıksan da çalmaya devam eder; bildirimden duraklatıp kapatabilirsin.", style = T.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Box(Modifier.align(Alignment.CenterHorizontally).height(44.dp).glass(22.dp).tap(22.dp) { Player.stop(ctx) }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text("Durdur", style = T.bodyM.copy(fontSize = 14.sp))
        }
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
                        VideoSurface(mp, ratio, Modifier.fillMaxSize())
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
