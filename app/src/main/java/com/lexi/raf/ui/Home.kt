@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.lexi.raf.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lexi.raf.data.Category
import com.lexi.raf.data.MediaStats
import com.lexi.raf.data.Volume
import com.lexi.raf.data.dateText
import com.lexi.raf.data.extOf
import com.lexi.raf.sizeText
import java.io.File

private val catIcon = mapOf(
    Category.DOCS to Ic.docs, Category.IMAGES to Ic.images, Category.VIDEOS to Ic.videos,
    Category.MUSIC to Ic.music, Category.DOWNLOADS to Ic.downloads, Category.ARCHIVES to Ic.archives,
)

@Composable
fun HomeScreen(
    vols: List<Volume>,
    stats: MediaStats?,
    onSearch: () -> Unit,
    onStorage: () -> Unit,
    onVolume: (Volume) -> Unit,
    onCategory: (Category) -> Unit,
    favCount: Int,
    onFavs: () -> Unit,
    onApps: () -> Unit,
    netCount: Int,
    onNet: () -> Unit,
    onShare: () -> Unit,
    tagNames: List<String>,
    tagCounts: List<Int>,
    onTag: (Int) -> Unit,
    onFile: (File) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Dosyalarım", style = T.h1, modifier = Modifier.weight(1f))
            RoundButton(Ic.search, onSearch)
        }

        val internal = vols.firstOrNull()
        if (internal != null) StorageCard(internal, stats, onStorage)

        if (internal != null && internal.free < internal.total / 10) {
            Row(
                Modifier.fillMaxWidth().glass(18.dp, fill = Color(0x1FFFA8A8), line = Color(0x66FFA8A8))
                    .tap(18.dp, onStorage).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Glyph(Ic.warn, C.danger)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Depolama neredeyse dolu", style = T.bodyM.copy(color = C.dangerText))
                    Text("Yer açmak için büyük dosyalara göz at", style = T.small)
                }
                Glyph(Ic.chevron, C.muted, size = 18.dp)
            }
        }

        if (vols.size > 1) {
            vols.drop(1).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { v ->
                        Column(
                            Modifier.weight(1f).glass(20.dp).tap(20.dp) { onVolume(v) }.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(v.name, style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${sizeText(v.used)} / ${sizeText(v.total)}", style = T.tiny)
                            Bar(listOf(v.used.toFloat() / v.total.coerceAtLeast(1) to C.accent), 4)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Kategoriler", style = T.h2)
            Category.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { c ->
                        Column(
                            Modifier.weight(1f).heightIn(min = 104.dp).glass(20.dp).tap(20.dp) { onCategory(c) }.padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Glyph(catIcon.getValue(c), C.accent)
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(c.label, style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13), maxLines = 1)
                                Text(stats?.sizes?.get(c)?.let(::sizeText) ?: if (stats == null) "…" else "0 B", style = T.tiny)
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).glass(20.dp).tap(20.dp, onFavs).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Glyph(Ic.star, C.accent)
            Text("Favoriler", style = T.bodyM, modifier = Modifier.weight(1f))
            Text("$favCount", style = T.small.copy(fontSize = T.small.fontSize * 14 / 13))
            Glyph(Ic.chevron, C.muted, size = 18.dp)
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).glass(20.dp).tap(20.dp, onApps).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Glyph(Ic.grid, C.accent)
            Text("Uygulamalar", style = T.bodyM, modifier = Modifier.weight(1f))
            Glyph(Ic.chevron, C.muted, size = 18.dp)
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).glass(20.dp).tap(20.dp, onNet).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Glyph(IC_NET, C.accent)
            Text("Ağ konumları", style = T.bodyM, modifier = Modifier.weight(1f))
            if (netCount > 0) Text("$netCount", style = T.small.copy(fontSize = T.small.fontSize * 14 / 13))
            Glyph(Ic.chevron, C.muted, size = 18.dp)
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).glass(20.dp).tap(20.dp, onShare).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Glyph(Ic.share, C.accent)
            Text("Wi-Fi ile paylaş", style = T.bodyM, modifier = Modifier.weight(1f))
            Glyph(Ic.chevron, C.muted, size = 18.dp)
        }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Etiketler", style = T.h2)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tagNames.forEachIndexed { i, n ->
                    Row(
                        Modifier.height(44.dp).glass(22.dp).tap(22.dp) { onTag(i) }.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(10.dp).background(TagColors[i], RoundedCornerShape(5.dp)))
                        Text(n, style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13))
                        Text("${tagCounts.getOrElse(i) { 0 }}", style = T.tiny)
                    }
                }
            }
        }

        if (!stats?.recents.isNullOrEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Son dosyalar", style = T.h2, modifier = Modifier.padding(bottom = 6.dp))
                stats!!.recents.forEach { f ->
                    ItemRow(false, extOf(f.name), f.name, "${sizeText(f.length())} · ${dateText(f.lastModified())}") { onFile(f) }
                }
            }
        }
    }
}

@Composable
private fun StorageCard(v: Volume, stats: MediaStats?, onClick: () -> Unit) {
    val total = v.total.coerceAtLeast(1).toFloat()
    val img = (stats?.sizes?.get(Category.IMAGES) ?: 0L) / total
    val vid = (stats?.sizes?.get(Category.VIDEOS) ?: 0L) / total
    val doc = (stats?.sizes?.get(Category.DOCS) ?: 0L) / total
    val other = (v.used / total - img - vid - doc).coerceAtLeast(0f)
    val freeLow = v.free < v.total / 10
    Column(
        Modifier.fillMaxWidth().glass(26.dp).tap(26.dp, onClick).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Text("Dahili depolama", style = T.small, modifier = Modifier.weight(1f))
            Text("${sizeText(v.free)} boş", style = T.small.copy(color = if (freeLow) C.danger else C.soft, fontWeight = T.bodyM.fontWeight))
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(sizeText(v.used), style = T.big)
            Text("/ ${sizeText(v.total)}", style = T.body.copy(color = C.muted), modifier = Modifier.padding(bottom = 6.dp))
        }
        Bar(listOf(img to C.seg1, vid to C.accent, doc to C.seg3, other to C.seg4), 10)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf("Görseller" to C.seg1, "Videolar" to C.accent, "Belgeler" to C.seg3, "Diğer" to C.seg4).forEach { (n, col) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(8.dp).background(col, RoundedCornerShape(4.dp)))
                    Text(n, style = T.tiny)
                }
            }
        }
    }
}

/** Parçalı doluluk çubuğu. */
@Composable
fun Bar(parts: List<Pair<Float, Color>>, height: Int) {
    Row(
        Modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape((height / 2).dp)).background(C.track),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val sum = parts.sumOf { it.first.toDouble() }.toFloat()
        parts.filter { it.first > 0.002f }.forEach { (f, col) ->
            Box(Modifier.weight(f).fillMaxHeight().background(col))
        }
        if (sum < 0.999f) Spacer(Modifier.weight(1f - sum.coerceAtMost(1f)).width(0.dp))
    }
}
