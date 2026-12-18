package com.lexi.raf.ui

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
    val focus = remember { FocusRequester() }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Arama", style = T.h1)
            Row(
                Modifier.fillMaxWidth().height(52.dp).glass(18.dp).clickable(remember { MutableInteractionSource() }, null) { focus.requestFocus() }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Glyph(Ic.search, C.muted)
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(if (inside) "Dosyaların içinde ara" else "Dosya adı ara", style = T.body.copy(color = C.muted, fontSize = T.body.fontSize * 16 / 15))
                    BasicTextField(
                        query, onQuery, singleLine = true,
                        textStyle = T.body.copy(fontSize = T.body.fontSize * 16 / 15),
                        cursorBrush = SolidColor(C.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                if (query.isNotEmpty()) Box(Modifier.size(36.dp).tap(18.dp) { onQuery("") }, contentAlignment = Alignment.Center) { Glyph(Ic.close, C.muted, size = 18.dp) }
            }
        }
        LazyRow(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Box(
                    Modifier.heightIn(min = 44.dp).glass(22.dp, fill = if (inside) C.accent else C.glass, line = if (inside) C.accent else C.glassLine)
                        .tap(22.dp) { onInside(!inside) }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Dosya içinde", style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13, color = if (inside) C.onAccent else C.text)) }
            }
            items(if (inside) emptyList() else Filter.entries) { f ->
                val on = f == filter
                Box(
                    Modifier.heightIn(min = 44.dp).glass(22.dp, fill = if (on) C.accent else C.glass, line = if (on) C.accent else C.glassLine)
                        .tap(22.dp) { onFilter(f) }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(f.label, style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13, color = if (on) C.onAccent else C.text)) }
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
        LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    ItemRow(e.isDir, e.ext, e.name, e.file.parent?.substringAfterLast("/0/", e.file.parent ?: "")?.ifBlank { "Dahili depolama" } ?: "", onMore = { onMore(e) }) { onOpen(e) }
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

/** Alt menü öğeleri: Favoriler bir sekme değil, Dosyalar'da favori görünümünü açar. */
enum class NavItem(val d: String) { HOME(Ic.home), FILES(Ic.folder), SEARCH(Ic.search), FAVS(Ic.star), SETTINGS(Ic.settings) }

/** Alta sabit gezinme çubuğu: yazısız 5 simge, seçilinin arkasında kayan yumuşak vurgu. */
@Composable
fun NavBar(current: NavItem, onSelect: (NavItem) -> Unit) {
    val items = NavItem.entries
    val pos by animateFloatAsState(items.indexOf(current).toFloat(), spring(dampingRatio = 0.8f, stiffness = 500f), label = "nav")
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().frost(RectangleShape, tint = Color(0xB30C0A14), fallback = Color(0xF20C0A14), line = null)
                .drawBehind { drawLine(Color(0x14FFFFFF), Offset(0f, 0f), Offset(size.width, 0f), 1f) }
                .clickable(remember { MutableInteractionSource() }, null) {}
                .navigationBarsPadding(),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 18.dp)) {
                val w = maxWidth / items.size
                Box(Modifier.offset(x = w * pos + (w - 60.dp) / 2, y = 8.dp).size(60.dp, 48.dp).background(C.accentSoft, RoundedCornerShape(24.dp)))
                Row(Modifier.fillMaxSize()) {
                    items.forEach { t ->
                        Box(Modifier.weight(1f).fillMaxHeight().padding(vertical = 8.dp).tap(24.dp) { onSelect(t) }, contentAlignment = Alignment.Center) {
                            Glyph(t.d, if (t == current) C.accent else C.muted)
                        }
                    }
                }
            }
        }
    }
}

/** "Yenilikler" penceresi. */
@Composable
fun UpdateDialog(info: UpdateInfo, onUpdate: () -> Unit, onLater: () -> Unit) {
    Dialog(onDismissRequest = onLater) {
        Column(
            Modifier.fillMaxWidth().glass(28.dp, fill = C.dialog, line = Color(0x24FFFFFF)).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Yeni sürüm: ${info.name}", style = T.h2.copy(fontSize = T.h2.fontSize * 19 / 16))
            Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Yenilikler", style = T.section)
                Text(info.notes.ifBlank { "Ayrıntı yok." }, style = T.body.copy(fontSize = T.small.fontSize * 14 / 13, color = C.soft, lineHeight = T.body.fontSize * 1.45f))
                if (info.size > 0) Text("Boyut: ${sizeText(info.size)}", style = T.small)
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(50.dp).glass(16.dp).tap(16.dp, onLater), contentAlignment = Alignment.Center) {
                    Text("Sonra", style = T.bodyM)
                }
                Box(Modifier.weight(1f).height(50.dp).background(C.accent, RoundedCornerShape(16.dp)).tap(16.dp, onUpdate), contentAlignment = Alignment.Center) {
                    Text("Güncelle", style = T.bodyM.copy(color = C.onAccent, fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}
