package com.lexi.raf.ui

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
import androidx.compose.foundation.lazy.item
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

/** Tarama sonucu: yinelenen dosya grupları ve boş klasörler. */
data class CleanResult(val dupes: List<List<File>>, val empty: List<File>)

/** Temizlik: yinelenen dosyalar (her gruptan en eskisi dışındakiler seçili gelir) ve boş klasörler. */
@Composable
fun CleanScreen(
    result: CleanResult?, status: String, selected: Set<String>, rootPath: String,
    onBack: () -> Unit, onToggle: (File) -> Unit, onOpen: (File) -> Unit,
    onDeleteSelected: () -> Unit, onDeleteEmpty: () -> Unit,
) {
    fun where(f: File) = f.parent?.removePrefix(rootPath)?.trim('/')?.ifBlank { "Dahili depolama" } ?: ""
    Column(Modifier.fillMaxSize()) {
        TopBar("Temizlik", onBack)
        Text(status, style = T.small, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp))
        if (result != null) LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                Text("Boş klasörler", style = T.section, modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp))
            }
            if (result.empty.isEmpty()) item { Text("Boş klasör yok.", style = T.small, modifier = Modifier.padding(8.dp)) }
            else {
                items(result.empty.take(30), key = { "bos:" + it.path }) { d -> ItemRow(true, "", d.name, where(d)) { onOpen(d) } }
                if (result.empty.size > 30) item { Text("ve ${result.empty.size - 30} klasör daha", style = T.small, modifier = Modifier.padding(8.dp)) }
                item {
                    Box(Modifier.padding(8.dp).height(44.dp).glass(22.dp).tap(22.dp, onDeleteEmpty).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                        Text("${result.empty.size} boş klasörü sil", style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13, color = C.danger))
                    }
                }
            }
            item {
                Text("Yinelenen dosyalar", style = T.section, modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 4.dp))
            }
            if (result.dupes.isEmpty()) item { Text("Yinelenen dosya yok.", style = T.small, modifier = Modifier.padding(8.dp)) }
            result.dupes.forEachIndexed { gi, g ->
                item(key = "grup:$gi") {
                    Text(
                        "${g.size} kopya · ${sizeText(g[0].length())} · ${sizeText(g[0].length() * (g.size - 1))} kazanılabilir",
                        style = T.small.copy(color = C.soft, fontWeight = T.bodyM.fontWeight),
                        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 2.dp),
                    )
                }
                items(g, key = { "dup:$gi:" + it.path }) { f ->
                    ItemRow(
                        false, extOf(f.name), f.name,
                        (if (f == g[0]) "Asıl · " else "") + where(f) + " · " + dateText(f.lastModified()),
                        selecting = true, selected = f.path in selected, onLong = { onToggle(f) },
                    ) { onToggle(f) }
                }
            }
        }
    }
    if (selected.isNotEmpty()) {
        val size = result?.dupes?.flatten()?.filter { it.path in selected }?.sumOf { it.length() } ?: 0L
        ActionBar(listOf(BarAction("${selected.size} kopyayı sil · ${sizeText(size)}", Ic.trash, danger = true, onClick = onDeleteSelected)))
    }
}
