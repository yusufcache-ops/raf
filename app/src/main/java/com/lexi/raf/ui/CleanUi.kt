package com.lexi.raf.ui

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lexi.raf.data.dateText
import com.lexi.raf.data.extOf
import com.lexi.raf.sizeText
import java.io.File

/** Tarama sonucu: yinelenen dosya grupları, büyük dosyalar, eski indirmeler ve boş klasörler. */
data class CleanResult(val dupes: List<List<File>>, val empty: List<File>, val big: List<File> = emptyList(), val oldDownloads: List<File> = emptyList())

/** Çöp kutusu satırının seçim anahtarı. */
const val TRASH_KEY = "__cop__"

/**
 * Yer aç (Claude Design · Yer aç): üstte işaretlenenlerin toplamı ve Sil;
 * altta yinelenen dosyalar, büyük dosyalar (50 MB ve üstü), eski indirmeler, çöp kutusu ve boş klasörler.
 */
@Composable
fun CleanScreen(
    result: CleanResult?, status: String, selected: Set<String>, rootPath: String,
    trashCount: Int, trashSize: Long,
    onBack: () -> Unit, onToggle: (String) -> Unit, onOpen: (File) -> Unit,
    onDeleteSelected: () -> Unit, onDeleteEmpty: () -> Unit,
) {
    fun where(f: File) = f.parentFile?.name?.takeIf { f.parent != rootPath } ?: "Dahili depolama"
    val files = result?.let { r -> (r.dupes.flatMap { it.drop(1) } + r.big + r.oldDownloads).distinctBy { it.path } }.orEmpty()
    val total = files.filter { it.path in selected }.sumOf { it.length() } + if (TRASH_KEY in selected) trashSize else 0L
    val any = selected.isNotEmpty()
    Column(Modifier.fillMaxSize()) {
        TopBar("Yer aç", onBack)
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 180.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                Row(
                    Modifier.fillMaxWidth().glass(26.dp).padding(start = 20.dp, end = 14.dp, top = 18.dp, bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(sizeText(total), style = T.big.copy(fontSize = 30.sp))
                        Text(if (result == null) status else if (any) "${selected.size} öğe işaretli" else "Silmek istediklerini işaretle", style = T.small)
                    }
                    Box(
                        Modifier.height(48.dp).background(if (any) C.ink else C.fillDark, RoundedCornerShape(24.dp))
                            .tap(24.dp) { if (any) onDeleteSelected() }.padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("Sil", style = T.bodyM.copy(color = C.onInk, fontWeight = FontWeight.SemiBold)) }
                }
            }
            if (result == null) return@LazyColumn
            fun section(title: String) = item(key = "b:$title") {
                Text(title, style = T.section, modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 6.dp))
            }
            fun rows(list: List<File>, tag: String, meta: (File) -> String) = items(list, key = { "$tag:" + it.path }) { f ->
                ItemRow(false, extOf(f.name), f.name, meta(f), selecting = true, selected = f.path in selected, onLong = { onOpen(f) }, file = f) { onToggle(f.path) }
            }
            val dupes = result.dupes.flatMap { it.drop(1) }
            if (dupes.isNotEmpty()) { section("Yinelenen dosyalar"); rows(dupes, "d") { "${sizeText(it.length())} · ${where(it)}" } }
            if (result.big.isNotEmpty()) { section("Büyük dosyalar"); rows(result.big, "b") { "${sizeText(it.length())} · ${where(it)}" } }
            if (result.oldDownloads.isNotEmpty()) { section("Eski indirmeler"); rows(result.oldDownloads, "o") { "${sizeText(it.length())} · ${dateText(it.lastModified())}" } }
            if (trashCount > 0) {
                section("Çöp kutusu")
                item(key = "cop") {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 60.dp).background(if (TRASH_KEY in selected) C.accentSoft else C.bg, RoundedCornerShape(18.dp))
                            .tap(18.dp) { onToggle(TRASH_KEY) }.padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(Modifier.size(44.dp).background(C.fill, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Glyph(Ic.trash, C.soft) }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Çöp kutusunu boşalt", style = T.bodyM)
                            Text("${sizeText(trashSize)} · $trashCount öğe", style = T.small)
                        }
                        CheckDot(TRASH_KEY in selected)
                    }
                }
            }
            if (result.empty.isNotEmpty()) {
                section("Boş klasörler")
                item(key = "bos") {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 60.dp).tap(18.dp, onDeleteEmpty).padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        ItemBadge(true, "")
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${result.empty.size} boş klasörü sil", style = T.bodyM)
                            Text("İçinde hiç dosya olmayan klasörler", style = T.small)
                        }
                        Glyph(Ic.chevron, C.muted, size = 18.dp)
                    }
                }
            }
            if (dupes.isEmpty() && result.big.isEmpty() && result.oldDownloads.isEmpty() && trashCount == 0 && result.empty.isEmpty()) item {
                EmptyState(Ic.check, C.accent, "Temizlenecek bir şey yok", "Yinelenen, büyük ya da eski dosya bulunamadı.")
            }
        }
    }
}
