package com.lexi.raf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexi.raf.data.Office
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Word, Excel, PowerPoint ve OpenDocument belgelerini uygulama içinde okunur halde gösterir. */
@Composable
fun OfficePreview(file: File, onError: () -> Unit) {
    var blocks by remember(file) { mutableStateOf<List<Office.Block>?>(null) }
    LaunchedEffect(file) {
        val r = withContext(Dispatchers.IO) { runCatching { Office.read(file) } }
        r.onSuccess { blocks = it }.onFailure { onError() }
    }
    val bs = blocks
    if (bs == null) { Text("Açılıyor…", style = T.small); return }
    SelectionContainer {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("Basit görünüm: yazı tipleri, resimler ve formüller gösterilmez.", style = T.tiny) }
            items(bs) { b ->
                when (b) {
                    is Office.Block.Heading -> Text(
                        b.text, style = T.h2.copy(fontSize = when (b.level) { 1 -> 22.sp; 2 -> 19.sp; else -> 17.sp }, lineHeight = 28.sp),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    is Office.Block.Para -> Text(b.text, style = T.body.copy(lineHeight = 23.sp, color = C.soft, fontWeight = if (b.bold) FontWeight.SemiBold else FontWeight.Normal))
                    is Office.Block.Table -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        b.title?.let { Text(it, style = T.section) }
                        TableView(b.rows)
                        if (b.cut) Text("İlk ${b.rows.size} satır gösteriliyor.", style = T.tiny)
                    }
                    is Office.Block.Slide -> Column(Modifier.fillMaxWidth().glass(20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Slayt ${b.number}", style = T.tiny)
                        if (b.title.isNotBlank()) Text(b.title, style = T.h2)
                        b.lines.forEach { Text(it, style = T.body.copy(fontSize = 14.sp, lineHeight = 21.sp, color = C.soft)) }
                        if (b.title.isBlank() && b.lines.isEmpty()) Text("Metin yok", style = T.small)
                    }
                }
            }
        }
    }
}

@Composable
private fun TableView(rows: List<List<String>>) {
    if (rows.isEmpty()) { Text("Boş tablo", style = T.small); return }
    Box(Modifier.fillMaxWidth().glass(14.dp).horizontalScroll(rememberScrollState())) {
        Column {
            rows.forEachIndexed { r, row ->
                Row(Modifier.background(if (r == 0) C.glass else androidx.compose.ui.graphics.Color.Transparent)) {
                    row.forEach { cell ->
                        Text(
                            cell, maxLines = 3, overflow = TextOverflow.Ellipsis,
                            style = T.small.copy(color = if (r == 0) C.text else C.soft, fontWeight = if (r == 0) FontWeight.Medium else FontWeight.Normal),
                            modifier = Modifier.widthIn(min = 72.dp).width(132.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
                if (r < rows.lastIndex) Box(Modifier.fillMaxWidth().padding(0.dp).background(C.divider, RoundedCornerShape(0.dp)).width(1.dp))
            }
        }
    }
}
