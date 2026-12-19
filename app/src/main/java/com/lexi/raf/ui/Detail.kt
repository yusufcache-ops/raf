@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.lexi.raf.ui

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lexi.raf.data.Entry
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState

/** Dosya detayı paneli (Claude Design · Dosya detayı). */
/** Detay panelinde bir bilgi satırı; [onClick] varsa dokunulabilir (ör. SHA-256 hesapla). */
data class Fact(val k: String, val v: String, val onClick: (() -> Unit)? = null)

data class DetailActions(
    val open: () -> Unit,
    val openWith: () -> Unit,
    val zip: () -> Unit,
    val share: () -> Unit,
    val rename: () -> Unit,
    val delete: () -> Unit,
    val shortcut: () -> Unit = {},
    val wifiSend: () -> Unit = {},
    val copy: () -> Unit = {},
    val move: () -> Unit = {},
    val copyPath: () -> Unit = {},
)

@Composable
fun DetailSheet(entry: Entry?, typeLabel: String, facts: List<Fact>, fav: Boolean, onFav: () -> Unit, tagList: List<com.lexi.raf.data.Tag>, tags: Set<Int>, onTag: (Int) -> Unit, onNewTag: () -> Unit = {}, actions: DetailActions, onClose: () -> Unit) {
    var last by remember { mutableStateOf(entry) }
    if (entry != null) last = entry
    val e = last
    AnimatedVisibility(entry != null, enter = fadeIn(androidx.compose.animation.core.tween(300)), exit = fadeOut(androidx.compose.animation.core.tween(220))) {
        Box(Modifier.fillMaxSize().background(C.scrim).clickable(remember { MutableInteractionSource() }, null, onClick = onClose))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(entry != null, enter = slideInVertically(androidx.compose.animation.core.tween(360, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f))) { it }, exit = slideOutVertically(androidx.compose.animation.core.tween(220, easing = androidx.compose.animation.core.FastOutLinearInEasing)) { it }) {
            if (e == null) return@AnimatedVisibility
            Column(
                Modifier.fillMaxWidth()
                    .frost(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), tint = C.sheet, fallback = C.sheet, line = null)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .navigationBarsPadding().heightIn(max = 720.dp).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).background(C.fillDark, RoundedCornerShape(2.dp)))
                // Başlık: en fazla 2 satır ad, tür ve boyut
                val size = facts.firstOrNull { it.k == "Boyut" || it.k == "İçerik" }?.v
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ItemBadge(e.isDir, e.ext, size = 48.dp, name = e.name, file = if (e.isDir) null else e.file)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(e.name, style = T.h2.copy(fontSize = 17.sp, lineHeight = 21.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(typeLabel, size).joinToString(" · "), style = T.small)
                    }
                    Box(Modifier.size(40.dp).glass(20.dp).tap(20.dp, onFav), contentAlignment = Alignment.Center) { Glyph(Ic.star, if (fav) C.accent else C.text, size = 20.dp, fill = fav) }
                    Box(Modifier.size(40.dp).glass(20.dp).tap(20.dp, onClose), contentAlignment = Alignment.Center) { Glyph(Ic.close, C.text, size = 20.dp) }
                }
                // Bilgi kartı: tarih, konum, medya bilgileri; tam yol kopyala ve SHA-256
                val path = facts.firstOrNull { it.k == "Tam yol" }
                val sha = facts.firstOrNull { it.k == "SHA-256" }
                val rows = facts.filter { it.k !in setOf("Boyut", "İçerik", "Tam yol", "SHA-256") }
                Column(
                    Modifier.fillMaxWidth().glass(18.dp, fill = C.bg).padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    rows.forEach { f ->
                        Row(if (f.onClick != null) Modifier.fillMaxWidth().tap(6.dp, f.onClick) else Modifier.fillMaxWidth()) {
                            Text(f.k, style = T.small, modifier = Modifier.width(96.dp))
                            Text(f.v, style = T.small.copy(color = if (f.onClick != null) C.accent else C.text), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                    }
                    if (path != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tam yol", style = T.small, modifier = Modifier.width(96.dp))
                        Text("Kopyala", style = T.small.copy(color = C.accent, fontWeight = FontWeight.Medium), modifier = Modifier.tap(6.dp, actions.copyPath).padding(vertical = 2.dp))
                        Box(Modifier.weight(1f))
                        if (sha != null && sha.v == "Hesapla") Text("SHA-256", style = T.small.copy(color = C.accent, fontWeight = FontWeight.Medium), modifier = Modifier.tap(6.dp) { sha.onClick?.invoke() }.padding(vertical = 2.dp))
                    }
                    if (sha != null && sha.v != "Hesapla") Row(Modifier.fillMaxWidth().tap(6.dp) { sha.onClick?.invoke() }) {
                        Text("SHA-256", style = T.small, modifier = Modifier.width(96.dp))
                        Text(sha.v.replace("\n", ""), style = T.small.copy(color = C.accent), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
                // Etiketler: tek satır, yana kayar
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tagList.forEach { t -> TagChip(t.name, tagColor(t.color), on = t.id in tags) { onTag(t.id) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).height(50.dp).background(C.ink, RoundedCornerShape(18.dp)).tap(18.dp, actions.open), contentAlignment = Alignment.Center) {
                        Text("Aç", style = T.bodyM.copy(color = C.onInk, fontWeight = FontWeight.SemiBold, fontSize = 16.sp))
                    }
                    if (!e.isDir) Box(Modifier.weight(1f).height(50.dp).glass(18.dp).tap(18.dp, actions.openWith), contentAlignment = Alignment.Center) {
                        Text("Birlikte aç", style = T.bodyM)
                    }
                }
                // İşlem listesi
                Column(Modifier.fillMaxWidth().glass(18.dp).padding(horizontal = 14.dp)) {
                    if (!e.isDir) { ActionLine(DetIc.wifi, "Wi-Fi ile gönder", onClick = actions.wifiSend); Line() }
                    ActionLine(Ic.share, "Paylaş", onClick = actions.share); Line()
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f).heightIn(min = 48.dp).tap(0.dp, actions.copy), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Glyph(Ic.copy, C.text, size = 20.dp); Text("Kopyala", style = T.bodyM)
                        }
                        Box(Modifier.width(1.dp).height(24.dp).background(C.divider))
                        Row(Modifier.weight(1f).heightIn(min = 48.dp).tap(0.dp, actions.move).padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Glyph(Ic.move, C.text, size = 20.dp); Text("Taşı", style = T.bodyM)
                        }
                    }
                    Line()
                    ActionLine(Ic.rename, "Yeniden adlandır", onClick = actions.rename)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val unzip = !e.isDir && e.ext in setOf("ZIP", "ZİP", "RAR", "7Z")
                    SmallAction(Ic.zip, if (unzip) "Buraya çıkar" else "Sıkıştır", Modifier.weight(1f), actions.zip)
                    SmallAction(Ic.home, "Ana ekran", Modifier.weight(1f), actions.shortcut)
                    Box(Modifier.size(44.dp).glass(16.dp).tap(16.dp, actions.delete), contentAlignment = Alignment.Center) { Glyph(Ic.trash, C.danger, size = 20.dp) }
                }
            }
        }
    }
}

private object DetIc { const val wifi = "M5 12.5a10 10 0 0 1 14 0M8 15.5a6 6 0 0 1 8 0M12 19h.01" }

@Composable
private fun ActionLine(d: String, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).tap(0.dp, onClick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Glyph(d, C.text, size = 20.dp)
        Text(label, style = T.bodyM)
    }
}

@Composable
private fun Line() = Box(Modifier.fillMaxWidth().height(1.dp).background(C.divider))

@Composable
private fun SmallAction(d: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(44.dp).glass(16.dp).tap(16.dp, onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Glyph(d, C.text, size = 18.dp)
        Text(label, style = T.bodyM.copy(fontSize = 14.sp), maxLines = 1)
    }
}
