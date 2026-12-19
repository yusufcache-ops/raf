@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.lexi.raf.ui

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
    val copy: () -> Unit = {},
    val move: () -> Unit = {},
    val copyPath: () -> Unit = {},
)

@Composable
fun DetailSheet(entry: Entry?, typeLabel: String, facts: List<Fact>, fav: Boolean, onFav: () -> Unit, tagNames: List<String>, tags: Set<Int>, onTag: (Int) -> Unit, actions: DetailActions, onClose: () -> Unit) {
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).background(C.fillDark, RoundedCornerShape(2.dp)))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ItemBadge(e.isDir, e.ext, size = 48.dp, name = e.name, file = if (e.isDir) null else e.file)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(e.name, style = T.h2.copy(fontSize = T.h2.fontSize * 18 / 16))
                        Text(typeLabel, style = T.small)
                    }
                    RoundButton(Ic.star, onFav, tint = if (fav) C.accent else C.text, fill = fav)
                    RoundButton(Ic.close, onClose)
                }
                Column {
                    facts.forEach { f ->
                        Row(
                            (if (f.onClick != null) Modifier.fillMaxWidth().tap(8.dp, f.onClick) else Modifier.fillMaxWidth()).padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text(f.k, style = T.small.copy(fontSize = T.small.fontSize * 14 / 13))
                            Text(f.v, style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13, color = if (f.onClick != null) C.accent else C.text), textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(C.divider))
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tagNames.forEachIndexed { i, n ->
                        val on = i in tags
                        Row(
                            Modifier.height(40.dp).glass(20.dp, fill = if (on) C.accentSoft else C.glass, line = if (on) TagColors[i] else C.glassLine).tap(20.dp) { onTag(i) }.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(Modifier.size(9.dp).background(TagColors[i], RoundedCornerShape(5.dp)))
                            Text(n, style = T.bodyM.copy(fontSize = T.small.fontSize))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f).height(52.dp).background(C.ink, RoundedCornerShape(18.dp)).tap(18.dp, actions.open), contentAlignment = Alignment.Center) {
                        Text("Aç", style = T.bodyM.copy(color = C.onAccent, fontWeight = FontWeight.SemiBold, fontSize = T.body.fontSize * 16 / 15))
                    }
                    if (!e.isDir) Box(Modifier.weight(1f).height(52.dp).glass(18.dp).tap(18.dp, actions.openWith), contentAlignment = Alignment.Center) {
                        Text("Birlikte aç", style = T.bodyM)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f).height(48.dp).glass(16.dp).tap(16.dp, actions.zip), contentAlignment = Alignment.Center) {
                        Text(if (!e.isDir && e.ext in setOf("ZIP", "ZİP", "RAR", "7Z")) "Buraya çıkar" else "ZIP olarak sıkıştır", style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13))
                    }
                    Box(Modifier.weight(1f).height(48.dp).glass(16.dp).tap(16.dp, actions.shortcut), contentAlignment = Alignment.Center) {
                        Text("Ana ekrana ekle", style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        BarAction("Kopyala", Ic.copy, onClick = actions.copy),
                        BarAction("Taşı", Ic.move, onClick = actions.move),
                        BarAction("Yolu kopyala", "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1", onClick = actions.copyPath),
                    ).forEach { a ->
                        Column(
                            Modifier.weight(1f).height(64.dp).glass(18.dp).tap(18.dp, a.onClick),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        ) {
                            Glyph(a.d, C.text)
                            Text(a.label, style = T.tiny.copy(color = C.text, fontWeight = FontWeight.Medium), maxLines = 1)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        BarAction("Paylaş", Ic.share, onClick = actions.share),
                        BarAction("Yeniden adlandır", Ic.rename, onClick = actions.rename),
                        BarAction("Sil", Ic.trash, danger = true, onClick = actions.delete),
                    ).forEach { a ->
                        val col = if (a.danger) C.danger else C.text
                        Column(
                            Modifier.weight(1f).height(64.dp).glass(18.dp).tap(18.dp, a.onClick),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        ) {
                            Glyph(a.d, col)
                            Text(a.label, style = T.tiny.copy(color = col, fontWeight = FontWeight.Medium), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
