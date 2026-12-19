package com.lexi.raf.ui

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lexi.raf.data.Trash
import com.lexi.raf.data.dateText
import com.lexi.raf.data.extOf
import com.lexi.raf.sizeText

/** Çöp kutusu (Claude Design · Çöp kutusu). */
@Composable
fun TrashScreen(items: List<Trash.Item>?, onBack: () -> Unit, onEmpty: () -> Unit, onItem: (Trash.Item) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Çöp kutusu", onBack) {
            if (!items.isNullOrEmpty()) Box(Modifier.height(44.dp).tap(22.dp, onEmpty).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                Text("Boşalt", style = T.bodyM.copy(color = C.danger, fontWeight = FontWeight.SemiBold, fontSize = T.small.fontSize * 14 / 13))
            }
        }
        Text("Öğeler 30 gün sonra kalıcı olarak silinir.", style = T.small, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp))
        when {
            items == null -> {}
            items.isEmpty() -> EmptyState(Ic.trash, C.accent, "Çöp kutusu boş", "Sildiğin dosyalar önce buraya gelir.")
            else -> LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 180.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(items, key = { it.dir.path + it.id }) { t ->
                    val dir = t.file.isDirectory
                    val where = t.orig.substringBeforeLast('/').substringAfterLast("/0/", "").ifBlank { "Dahili depolama" }
                    Box(Modifier.animateItem(placementSpec = tween(300, easing = RafEase))) { ItemRow(dir, if (dir) "" else extOf(t.name), t.name, "${if (dir) "Klasör" else sizeText(t.file.length())} · $where · ${dateText(t.time)}", onMore = { onItem(t) }) { onItem(t) } }
                }
            }
        }
    }
}
