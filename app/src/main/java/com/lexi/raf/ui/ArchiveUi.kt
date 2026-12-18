package com.lexi.raf.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lexi.raf.data.Arc
import com.lexi.raf.data.ArcEntry
import com.lexi.raf.data.ArcPasswordException
import com.lexi.raf.data.dateText
import com.lexi.raf.data.extOf
import com.lexi.raf.sizeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Arşivin içinde klasör gibi gezinme: dosyaya dokununca açılır, seçilenler ya da tümü çıkarılır. */
@Composable
fun ArchiveScreen(
    archive: File, password: String?, backEnabled: Boolean,
    onPassword: (wrong: Boolean) -> Unit,
    onClose: () -> Unit,
    onOpen: (ArcEntry) -> Unit,
    onExtract: (paths: Set<String>, base: String) -> Unit,
    onExtractAll: (topLevel: Set<String>) -> Unit,
) {
    var all by remember(archive) { mutableStateOf<List<ArcEntry>?>(null) }
    var error by remember(archive) { mutableStateOf<String?>(null) }
    var dir by rememberSaveable(archive.path) { mutableStateOf("") }
    var selected by remember(archive) { mutableStateOf<Set<String>>(emptySet()) }

    var locked by remember(archive) { mutableStateOf<Boolean?>(null) } // null: kilitli değil; true: girilen şifre tutmadı
    LaunchedEffect(archive, password) {
        val r = withContext(Dispatchers.IO) { runCatching { Arc.list(archive, password) } }
        r.onSuccess { all = it; locked = null }.onFailure {
            if (it is ArcPasswordException) { locked = it.wrong; onPassword(it.wrong) }
            else error = it.message?.takeIf { m -> m.isNotBlank() } ?: "Arşiv açılamadı"
        }
    }

    fun up() { if (selected.isNotEmpty()) selected = emptySet() else if (dir.isEmpty()) onClose() else dir = dir.substringBeforeLast('/', "") }
    BackHandler(backEnabled) { up() }

    val items = remember(all, dir) { all?.let { Arc.children(it, dir) } }
    Backdrop {
        Column(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) {}) {
            if (selected.isEmpty()) TopBar(archive.name, ::up) else TopBar("${selected.size} seçildi", { selected = emptySet() }) {
                Box(Modifier.height(44.dp).tap(22.dp) { items?.let { l -> selected = if (selected.size == l.size) emptySet() else l.map { it.path }.toSet() } }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text("Tümü", style = T.bodyM.copy(color = C.accent, fontWeight = FontWeight.SemiBold, fontSize = T.small.fontSize * 14 / 13))
                }
            }
            Text(
                (listOf("Arşiv") + dir.split('/').filter { it.isNotEmpty() }).joinToString(" › "),
                style = T.small.copy(fontWeight = T.bodyM.fontWeight), maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 24.dp, end = 20.dp, top = 14.dp, bottom = 8.dp),
            )
            val err = error
            when {
                err != null -> EmptyState(Ic.warn, C.danger, "Arşiv açılamadı", err)
                locked != null -> EmptyState(Ic.warn, C.accent, "Bu arşiv şifreli", "İçini görmek için şifreyi gir.", "Şifre gir") { onPassword(locked == true) }
                items == null -> Text("Açılıyor…", style = T.small, modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp))
                items.isEmpty() -> EmptyState(Ic.folder, C.accent, "Bu klasör boş", "Arşivin bu bölümünde öğe yok.")
                else -> LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 180.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(items, key = { it.path }) { e ->
                        fun toggle() { selected = if (e.path in selected) selected - e.path else selected + e.path }
                        ItemRow(
                            e.isDir, if (e.isDir) "" else extOf(e.name), e.name,
                            if (e.isDir) "Klasör" else listOfNotNull(sizeText(e.size), if (e.modified > 0) dateText(e.modified) else null).joinToString(" · "),
                            selecting = selected.isNotEmpty(), selected = e.path in selected, onLong = ::toggle,
                        ) {
                            when {
                                selected.isNotEmpty() -> toggle()
                                e.isDir -> dir = e.path
                                else -> onOpen(e)
                            }
                        }
                    }
                }
            }
        }
        val list = all
        if (error == null && list != null) {
            if (selected.isNotEmpty()) ActionBar(listOf(
                BarAction("Seçilenleri çıkar", Ic.zip) { val p = selected; selected = emptySet(); onExtract(p, dir) },
                BarAction("Vazgeç", Ic.close) { selected = emptySet() },
            )) else ActionBar(listOf(
                BarAction("Tümünü çıkar", Ic.zip) { onExtractAll(Arc.children(list, "").map { it.path }.toSet()) },
                BarAction("Kapat", Ic.close, onClick = onClose),
            ))
        }
    }
}
