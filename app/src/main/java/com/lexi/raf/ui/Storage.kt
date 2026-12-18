package com.lexi.raf.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lexi.raf.data.Category
import com.lexi.raf.data.Entry
import com.lexi.raf.data.MediaStats
import com.lexi.raf.data.Volume
import com.lexi.raf.sizeText

/** Depolama analizi (Claude Design · Depolama analizi). */
@Composable
fun StorageScreen(
    vol: Volume?, stats: MediaStats?, big: List<Entry>?,
    onBack: () -> Unit, onCategory: (Category) -> Unit, onOpen: (Entry) -> Unit, onMore: (Entry) -> Unit, onClean: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Depolama", onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (vol != null) {
                val total = vol.total.coerceAtLeast(1).toFloat()
                val img = (stats?.sizes?.get(Category.IMAGES) ?: 0L) / total
                val vid = (stats?.sizes?.get(Category.VIDEOS) ?: 0L) / total
                val doc = (stats?.sizes?.get(Category.DOCS) ?: 0L) / total
                val other = (vol.used / total - img - vid - doc).coerceAtLeast(0f)
                val low = vol.free < vol.total / 10
                Column(Modifier.fillMaxWidth().glass(26.dp).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(sizeText(vol.used), style = T.big)
                        Text("/ ${sizeText(vol.total)}", style = T.body.copy(color = C.muted), modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Bar(listOf(img to C.seg1, vid to C.accent, doc to C.seg4, other to C.segOther), 10)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        listOf("Görseller" to C.seg1, "Videolar" to C.accent, "Belgeler" to C.seg4, "Diğer" to C.segOther).forEach { (n, col) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(8.dp).background(col, RoundedCornerShape(4.dp)))
                                Text(n, style = T.tiny)
                            }
                        }
                    }
                    Text(
                        if (low) "${sizeText(vol.free)} boş · depolama neredeyse dolu" else "${sizeText(vol.free)} boş",
                        style = T.small.copy(color = if (low) C.danger else C.soft, fontWeight = T.bodyM.fontWeight),
                    )
                    AccentButton("Yer aç", onClean, Modifier.fillMaxWidth(), height = 48.dp)
                }
            }

            Text("Kategoriler", style = T.section, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
            Column(Modifier.fillMaxWidth().glass(22.dp).padding(horizontal = 16.dp, vertical = 2.dp)) {
                val maxSize = Category.entries.maxOf { stats?.sizes?.get(it) ?: 0L }.coerceAtLeast(1)
                Category.entries.forEach { c ->
                    val sz = stats?.sizes?.get(c) ?: 0L
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 60.dp).tap(0.dp) { onCategory(c) }.padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    ) {
                        Row(Modifier.fillMaxWidth()) {
                            Text(c.label, style = T.bodyM, modifier = Modifier.weight(1f))
                            Text(if (stats == null) "…" else sizeText(sz), style = T.small.copy(fontSize = T.small.fontSize * 14 / 13))
                        }
                        Bar(listOf(sz.toFloat() / maxSize to C.accent), 4)
                    }
                }
            }

            Text("En büyük dosyalar", style = T.section, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                when {
                    big == null -> Text("Hesaplanıyor…", style = T.small, modifier = Modifier.padding(8.dp))
                    big.isEmpty() -> Text("Dosya bulunamadı", style = T.small, modifier = Modifier.padding(8.dp))
                    else -> big.forEach { e ->
                        val where = e.file.parent?.substringAfterLast("/0/", "")?.ifBlank { "Dahili depolama" } ?: ""
                        ItemRow(false, e.ext, e.name, "${sizeText(e.size)} · $where", onMore = { onMore(e) }, file = e.file) { onOpen(e) }
                    }
                }
            }
        }
    }
}
