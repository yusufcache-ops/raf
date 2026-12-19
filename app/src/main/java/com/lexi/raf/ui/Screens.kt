@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.lexi.raf.ui

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.imePadding
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import com.lexi.raf.data.Entry
import com.lexi.raf.data.Filter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.lexi.raf.sizeText
import com.lexi.raf.update.UpdateInfo

/** İzin ekranı (Claude Design · İzin ekranı). */
@Composable
fun PermissionScreen(onGrant: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(start = 28.dp, end = 28.dp, top = 84.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Box(Modifier.size(84.dp).glass(28.dp), contentAlignment = Alignment.Center) { Glyph(Ic.folder, C.accent, size = 36.dp) }
        Text("Dosyalarına erişim izni gerekiyor", style = T.h1.copy(lineHeight = T.h1.fontSize * 1.15f))
        Text("Klasörlerin ve dosyaların gösterilebilmesi için depolama erişimine izin vermen gerekir.", style = T.body.copy(color = C.muted, lineHeight = T.body.fontSize * 1.5f))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(
                "Dahili depolama, SD kart ve USB için geçerlidir",
                "Dosyaların cihazında kalır",
                "İzni istediğin zaman sistem ayarlarından kapatabilirsin",
            ).forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Glyph(Ic.check, C.accent)
                    Text(it, style = T.body.copy(fontSize = T.small.fontSize * 14 / 13))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        AccentButton("Erişime izin ver", onGrant, Modifier.fillMaxWidth())
        Text(
            "Açılan sayfada Raf için \"Tüm dosyalara erişime izin ver\"i aç, sonra geri dön.",
            style = T.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Arama (Claude Design · Arama). */
@Composable
fun SearchScreen(
    query: String, onQuery: (String) -> Unit,
    filter: Filter, onFilter: (Filter) -> Unit,
    results: List<Entry>?, history: List<String>,
    onSubmit: () -> Unit, onClearHistory: () -> Unit,
    onOpen: (Entry) -> Unit, onMore: (Entry) -> Unit,
    inside: Boolean, onInside: (Boolean) -> Unit, status: String?,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Arama", style = T.h1)
            // Arama kutusu alt paneldedir
        }
        FlowRow(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            run {
                Box(
                    Modifier.heightIn(min = 44.dp).glass(22.dp, fill = if (inside) C.ink else C.glass, line = if (inside) C.ink else C.glassLine)
                        .tap(22.dp) { onInside(!inside) }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Dosya içinde", style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13, color = if (inside) C.onInk else C.text)) }
            }
            Filter.entries.forEach { f ->
                val on = f == filter
                Box(
                    Modifier.heightIn(min = 44.dp).glass(22.dp, fill = if (on) C.ink else C.glass, line = if (on) C.ink else C.glassLine)
                        .tap(22.dp) { onFilter(f) }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(f.label, style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13, color = if (on) C.onInk else C.text)) }
            }
        }
        val showHist = query.isBlank() && (inside || filter == Filter.ALL)
        Text(
            when {
                showHist -> if (history.isEmpty()) "" else "Son aramalar"
                status != null -> status
                results == null -> "Aranıyor…"
                results.size >= 300 -> "300+ sonuç"
                else -> "${results.size} sonuç"
            },
            style = T.small, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp),
        )
        LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 180.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (showHist) {
                items(history) { h ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).tap(16.dp) { onQuery(h) }.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Glyph("M12 7v5l3 2M12 21a9 9 0 1 1 0-18 9 9 0 0 1 0 18z", C.muted)
                        Text(h, style = T.body)
                    }
                }
                if (history.isNotEmpty()) item {
                    Box(Modifier.heightIn(min = 44.dp).tap(12.dp, onClearHistory).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        Text("Geçmişi temizle", style = T.bodyM.copy(color = C.accent, fontWeight = FontWeight.SemiBold, fontSize = T.small.fontSize * 14 / 13))
                    }
                }
            } else if (results != null) {
                items(results, key = { it.file.path }) { e ->
                    ItemRow(e.isDir, e.ext, e.name, e.file.parent?.substringAfterLast("/0/", e.file.parent ?: "")?.ifBlank { "Dahili depolama" } ?: "", onMore = { onMore(e) }, file = if (e.isDir) null else e.file) { onOpen(e) }
                }
                if (results.isEmpty()) item {
                    Column(Modifier.fillMaxWidth().padding(top = 100.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sonuç bulunamadı", style = T.bodyM.copy(fontSize = T.body.fontSize * 16 / 15))
                        Text("Başka bir ad dene ya da filtreyi değiştir.", style = T.small)
                    }
                }
            }
        }
    }
}

enum class Tab(val label: String, val d: String) {
    HOME("Ana sayfa", Ic.home), FILES("Dosyalar", Ic.folder), SEARCH("Arama", Ic.search), SETTINGS("Ayarlar", Ic.settings)
}

/** Alt paneldeki sekmeler. Arama bir sekme değil: paneldeki kutu Arama ekranını açar. */
enum class NavItem(val label: String, val d: String) {
    HOME("Ana sayfa", Ic.home), FILES("Dosyalar", Ic.folder), FAVS("Favoriler", Ic.star), SETTINGS("Ayarlar", Ic.settings)
}

/** Alt panelin dış kabı: kenarlardan ve alttan 12 dp, köşe 28 dp, sıcak gölge. */
@Composable
fun PanelShell(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().navigationBarsPadding().imePadding().padding(12.dp), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().warmShadow(18.dp, RoundedCornerShape(28.dp))
                .frost(RoundedCornerShape(28.dp), C.glass, C.glass)
                .clickable(remember { MutableInteractionSource() }, null) {}
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}

/** Panelin toplam yüksekliği (içerik bunun üstünde biter). */
val PanelHeight = 146.dp

/**
 * Gezinme paneli: + düğmesi, arama kutusu ve 4 yazılı sekme.
 * [current] null ise (ör. Arama ekranı) hiçbir sekme seçili görünmez.
 */
@Composable
fun NavPanel(
    current: NavItem?, onSelect: (NavItem) -> Unit, onPlus: () -> Unit,
    searching: Boolean, query: String, onQuery: (String) -> Unit, onSearch: () -> Unit, onSubmit: () -> Unit,
) {
    val items = NavItem.entries
    val shownIdx = current?.let { items.indexOf(it) }
    val pos by animateFloatAsState((shownIdx ?: 0).toFloat(), tween(320, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)), label = "nav")
    val hlAlpha by animateFloatAsState(if (shownIdx != null) 1f else 0f, tween(200), label = "hl")
    val focus = remember { FocusRequester() }
    PanelShell {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(44.dp).background(C.fill, RoundedCornerShape(22.dp)).tap(22.dp, onPlus), contentAlignment = Alignment.Center) {
                Glyph("M12 5v14M5 12h14", C.text, stroke = 1.6f)
            }
            Row(
                Modifier.weight(1f).height(44.dp).background(C.bg, RoundedCornerShape(22.dp)).border(1.dp, C.glassLine, RoundedCornerShape(22.dp))
                    .then(if (searching) Modifier.clickable(remember { MutableInteractionSource() }, null) { focus.requestFocus() } else Modifier.tap(22.dp, onSearch))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Glyph(Ic.search, C.muted, size = 20.dp, stroke = 1.6f)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty() || !searching) Text("Dosyalarda ara", style = T.body.copy(color = C.muted, fontSize = 16.sp), maxLines = 1)
                    if (searching) {
                        BasicTextField(
                            query, onQuery, singleLine = true,
                            textStyle = T.body.copy(fontSize = 16.sp),
                            cursorBrush = SolidColor(C.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        )
                        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                    }
                }
                if (searching && query.isNotEmpty()) Box(Modifier.size(32.dp).tap(16.dp) { onQuery("") }, contentAlignment = Alignment.Center) { Glyph(Ic.close, C.muted, size = 18.dp) }
            }
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(52.dp),
        ) {
            val w = maxWidth / items.size
            Box(
                Modifier.offset(x = w * pos + 1.dp).width(w - 2.dp).fillMaxHeight()
                    .graphicsLayer { alpha = hlAlpha }
                    .background(C.fill, RoundedCornerShape(18.dp))
            )
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                items.forEachIndexed { i, t ->
                    val on = i == shownIdx
                    Column(
                        Modifier.weight(1f).fillMaxHeight().tap(18.dp) { onSelect(t) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    ) {
                        Glyph(t.d, if (on) C.text else C.muted, size = 20.dp, stroke = 1.6f)
                        Text(t.label, style = T.tiny.copy(color = if (on) C.text else C.muted), maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Seçim paneli: kapat, "3 seçildi", yeniden adlandır, diğer, Tümü; altta 5 işlem. */
@Composable
fun SelectPanel(count: Int, onClose: () -> Unit, onRename: () -> Unit, onMore: () -> Unit, onAll: () -> Unit, actions: List<BarAction>) {
    PanelShell {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.size(44.dp).background(C.fill, RoundedCornerShape(22.dp)).tap(22.dp, onClose), contentAlignment = Alignment.Center) { Glyph(Ic.close, C.text, stroke = 1.6f) }
            Text("$count seçildi", style = T.h1s.copy(fontSize = 20.sp), modifier = Modifier.weight(1f).padding(start = 8.dp))
            Box(Modifier.size(44.dp).tap(22.dp, onRename), contentAlignment = Alignment.Center) { Glyph(Ic.rename, C.text, size = 20.dp, stroke = 1.6f) }
            Box(Modifier.size(44.dp).tap(22.dp, onMore), contentAlignment = Alignment.Center) { Glyph(Ic.more, C.text, size = 20.dp, stroke = 2.6f) }
            Box(Modifier.height(44.dp).tap(22.dp, onAll).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                Text("Tümü", style = T.bodyM.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = C.accent))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            actions.forEach { a ->
                val col = if (a.danger) C.danger else C.text
                Column(
                    Modifier.weight(1f).height(52.dp).tap(18.dp, a.onClick),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    Glyph(a.d, col, size = 20.dp, stroke = 1.6f)
                    Text(a.label, style = T.tiny.copy(color = col), maxLines = 1)
                }
            }
        }
    }
}

/** Güncelleme alt sayfasının halleri (Claude Design · Güncelleme). */
sealed class UpdSheet {
    data class Ready(val info: UpdateInfo) : UpdSheet()
    data class Loading(val info: UpdateInfo, val percent: Int) : UpdSheet()
    data class Installing(val info: UpdateInfo) : UpdSheet()
    data object UpToDate : UpdSheet()
    data object CheckFailed : UpdSheet()
    data object DownloadFailed : UpdSheet()
}

/** Alttan açılan sayfa kabı: perde, üst köşeler 30 dp, tutamak. */
@Composable
fun BottomSheetShell(visible: Boolean, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(tween(300)), exit = fadeOut(tween(220))) {
        Box(Modifier.fillMaxSize().background(C.scrim).clickable(remember { MutableInteractionSource() }, null, onClick = onClose))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible,
            enter = slideInVertically(tween(360, easing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f))) { it },
            exit = slideOutVertically(tween(220)) { it },
        ) {
            Column(
                Modifier.fillMaxWidth().background(C.sheet, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).background(C.fillDark, RoundedCornerShape(2.dp)))
                content()
            }
        }
    }
}

@Composable
fun UpdateSheet(st: UpdSheet?, version: String, onUpdate: () -> Unit, onLater: () -> Unit, onRetry: () -> Unit) {
    var last by remember { mutableStateOf(st) }
    if (st != null) last = st
    val busy = st is UpdSheet.Loading || st is UpdSheet.Installing
    BottomSheetShell(st != null, onClose = { if (!busy) onLater() }) {
        val title = T.h1s.copy(fontSize = 24.sp)
        when (val x = last) {
            is UpdSheet.Ready, is UpdSheet.Loading, is UpdSheet.Installing -> {
                val info = when (x) { is UpdSheet.Ready -> x.info; is UpdSheet.Loading -> x.info; is UpdSheet.Installing -> x.info; else -> null }!!
                Text("Yeni sürüm hazır", style = title)
                Text(listOfNotNull("Raf ${info.name}", if (info.size > 0) sizeText(info.size) else null).joinToString(" · "), style = T.small.copy(fontSize = 14.sp))
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 260.dp).glass(18.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Neler yeni", style = T.small)
                    Text(info.notes.ifBlank { "Ayrıntı yok." }, style = T.body.copy(lineHeight = 22.sp))
                }
                when (x) {
                    is UpdSheet.Loading -> Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        Row { Text("İndiriliyor", style = T.small, modifier = Modifier.weight(1f)); Text("%${x.percent}", style = T.small) }
                        Bar(listOf(x.percent / 100f to C.accent), 6)
                    }
                    is UpdSheet.Installing -> AccentButton("Yükle ve yeniden başlat", onUpdate, Modifier.fillMaxWidth(), height = 52.dp)
                    else -> {
                        AccentButton("Şimdi güncelle", onUpdate, Modifier.fillMaxWidth(), height = 52.dp)
                        Box(Modifier.fillMaxWidth().height(48.dp).tap(16.dp, onLater), contentAlignment = Alignment.Center) { Text("Sonra", style = T.bodyM) }
                    }
                }
            }
            UpdSheet.UpToDate -> {
                Text("Raf güncel", style = title)
                Text("Sürüm $version yüklü. Daha yeni bir sürüm yok.", style = T.small.copy(fontSize = 14.sp))
                AccentButton("Tamam", onLater, Modifier.fillMaxWidth(), height = 52.dp)
            }
            UpdSheet.CheckFailed, UpdSheet.DownloadFailed -> {
                Text(if (x == UpdSheet.DownloadFailed) "İndirilemedi" else "Denetlenemedi", style = title)
                Text(
                    if (x == UpdSheet.DownloadFailed) "Güncelleme indirilirken bağlantı kesildi. İnternetini kontrol edip tekrar dene."
                    else "Güncelleme sunucusuna ulaşılamadı. İnternetini kontrol edip tekrar dene.",
                    style = T.small.copy(fontSize = 14.sp, lineHeight = 20.sp),
                )
                AccentButton("Tekrar dene", onRetry, Modifier.fillMaxWidth(), height = 52.dp)
                Box(Modifier.fillMaxWidth().height(48.dp).tap(16.dp, onLater), contentAlignment = Alignment.Center) { Text("Vazgeç", style = T.bodyM) }
            }
            null -> {}
        }
    }
}

/** APK yükleme sayfası: ikon, ad, sürüm; yüklüyse "Güncelle". */
@Composable
fun ApkSheet(file: java.io.File?, info: com.lexi.raf.update.ApkInstaller.Info?, busy: Boolean, onInstall: () -> Unit, onOpenWith: () -> Unit, onClose: () -> Unit) {
    var last by remember { mutableStateOf(file) }
    if (file != null) last = file
    val f = last
    BottomSheetShell(file != null, onClose = onClose) {
        if (f == null) return@BottomSheetShell
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ItemBadge(false, "APK", size = 56.dp, name = f.name, file = f.takeIf { it.extension.equals("apk", true) })
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(info?.label ?: f.name, style = T.h1s.copy(fontSize = 20.sp), maxLines = 2)
                Text(listOfNotNull(info?.version?.let { "Sürüm $it" }, sizeText(f.length()), info?.parts?.takeIf { it > 1 }?.let { "$it parça" }).joinToString(" · "), style = T.small)
            }
        }
        if (info != null) Column(Modifier.fillMaxWidth().glass(18.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(info.pkg, style = T.small)
            Text(
                when {
                    info.installed == null -> "Bu uygulama telefonda yüklü değil."
                    info.installed == info.version -> "Bu sürüm zaten yüklü (${info.installed})."
                    else -> "Yüklü sürüm: ${info.installed}"
                },
                style = T.body,
            )
        } else Text("Bu paket okunamadı; bozuk ya da şifreli olabilir.", style = T.small.copy(color = C.danger))
        if (busy) Text("Yükleniyor… Açılan sistem penceresinden onayla.", style = T.small)
        else if (info != null) AccentButton(if (info.installed == null) "Yükle" else "Güncelle", onInstall, Modifier.fillMaxWidth(), height = 52.dp)
        Box(Modifier.fillMaxWidth().height(48.dp).tap(16.dp, onOpenWith), contentAlignment = Alignment.Center) { Text("Birlikte aç", style = T.bodyM) }
    }
}

/** QR kodu çizer (ZXing ile üretilir; koyu temada da okunsun diye beyaz zeminde). */
@Composable
fun QrCode(text: String, size: androidx.compose.ui.unit.Dp) {
    val bmp = remember(text) {
        runCatching {
            val m = com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, 0, 0, mapOf(com.google.zxing.EncodeHintType.MARGIN to 1))
            val b = android.graphics.Bitmap.createBitmap(m.width, m.height, android.graphics.Bitmap.Config.ARGB_8888)
            for (y in 0 until m.height) for (x in 0 until m.width) b.setPixel(x, y, if (m[x, y]) 0xFF1F1D1A.toInt() else 0xFFFFFFFF.toInt())
            b.asImageBitmap()
        }.getOrNull()
    }
    if (bmp != null) androidx.compose.foundation.Image(
        bmp, contentDescription = "QR kod", filterQuality = androidx.compose.ui.graphics.FilterQuality.None,
        modifier = Modifier.size(size).background(Color.White, RoundedCornerShape(16.dp)).padding(10.dp),
    )
}

/** Wi-Fi ile gönderme sayfası: QR kod, adres ve indirme sayısı. */
@Composable
fun SendSheet(files: List<java.io.File>?, addr: String?, err: String?, downloads: Int, onCopy: (String) -> Unit, onClose: () -> Unit) {
    var last by remember { mutableStateOf(files) }
    if (files != null) last = files
    val fs = last.orEmpty()
    BottomSheetShell(files != null, onClose = onClose) {
        Text("Wi-Fi ile gönder", style = T.h1s.copy(fontSize = 24.sp))
        Text("${fs.size} dosya · ${sizeText(fs.sumOf { it.length() })}", style = T.small.copy(fontSize = 14.sp))
        when {
            err != null -> Text(err, style = T.body.copy(color = C.danger))
            addr == null -> Text("Başlatılıyor…", style = T.small)
            else -> {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    QrCode(addr, 210.dp)
                    Row(
                        Modifier.tap(14.dp) { onCopy(addr) }.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(addr, style = T.h2.copy(fontSize = 18.sp), textAlign = TextAlign.Center)
                        Glyph(Ic.copy, C.muted, size = 18.dp)
                    }
                }
                Text(
                    "Karşı cihaz aynı Wi-Fi'da olmalı. Kamerayla QR'ı okut ya da adresi tarayıcıya yaz; adrese dokununca kopyalanır." +
                        if (downloads > 0) "\n$downloads kez indirildi." else "",
                    style = T.small.copy(fontSize = 14.sp, lineHeight = 20.sp),
                )
            }
        }
        AccentButton("Bitir", onClose, Modifier.fillMaxWidth(), height = 52.dp)
    }
}

/** Android/data erişimi: Raf'ın içindeki kablosuz ADB'nin durumu, eşleştirme ve bağlanma. */
@Composable
fun AdbSheet(visible: Boolean, busy: Boolean, onPair: () -> Unit, onConnect: () -> Unit, onDisconnect: () -> Unit, onDevSettings: () -> Unit, onClose: () -> Unit) {
    val st = com.lexi.raf.data.Adb.state
    val paired = com.lexi.raf.data.Adb.paired
    BottomSheetShell(visible, onClose = onClose) {
        Text("Android/data erişimi", style = T.h1s.copy(fontSize = 24.sp))
        Text(
            when (st) {
                com.lexi.raf.data.Adb.State.ON -> "Bağlı. Android/data ve Android/obb klasörlerini açıp düzenleyebilirsin."
                com.lexi.raf.data.Adb.State.CONNECTING -> "Bağlanılıyor…"
                else -> if (paired) "Eşleşmiş, bağlı değil. Kablosuz hata ayıklama açıkken Bağlan'a bas." else "Android bu klasörleri uygulamalara kapatıyor. Raf, telefonun kablosuz hata ayıklamasına bağlanarak açar; Shizuku gerekmez."
            },
            style = T.body,
        )
        com.lexi.raf.data.Adb.lastError?.takeIf { st == com.lexi.raf.data.Adb.State.OFF }?.let { Text(it, style = T.small.copy(color = C.danger)) }
        if (!paired) Column(Modifier.fillMaxWidth().glass(18.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Bir kez eşleştirme", style = T.bodyM)
            Text("1. Ayarlar › Telefon hakkında › Yapım numarasına 7 kez dokun (Geliştirici seçenekleri açılır).", style = T.small)
            Text("2. Geliştirici seçenekleri › Kablosuz hata ayıklama'yı aç (Wi-Fi'a bağlı olmalısın).", style = T.small)
            Text("3. Aşağıdan Eşleştir'e bas; bir bildirim gelir. Ayarlar'da \"Eşleştirme koduyla eşle\"ye bas, 6 haneli kodu bildirime yaz.", style = T.small)
            Text("Telefon yeniden başlayınca ya da Wi-Fi değişince kablosuz hata ayıklamayı yeniden açman gerekebilir.", style = T.small)
        }
        when {
            busy || st == com.lexi.raf.data.Adb.State.CONNECTING -> Text("Bekle…", style = T.small)
            st == com.lexi.raf.data.Adb.State.ON -> Box(Modifier.fillMaxWidth().height(48.dp).tap(16.dp, onDisconnect), contentAlignment = Alignment.Center) { Text("Bağlantıyı kes", style = T.bodyM.copy(color = C.danger)) }
            paired -> {
                AccentButton("Bağlan", onConnect, Modifier.fillMaxWidth(), height = 52.dp)
                Box(Modifier.fillMaxWidth().height(48.dp).tap(16.dp, onPair), contentAlignment = Alignment.Center) { Text("Yeniden eşleştir", style = T.bodyM) }
            }
            else -> AccentButton("Eşleştir", onPair, Modifier.fillMaxWidth(), height = 52.dp)
        }
        if (st != com.lexi.raf.data.Adb.State.ON) Box(Modifier.fillMaxWidth().height(44.dp).tap(16.dp, onDevSettings), contentAlignment = Alignment.Center) { Text("Geliştirici seçeneklerini aç", style = T.small.copy(color = C.soft)) }
    }
}
