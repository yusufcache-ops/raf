package com.lexi.raf.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lexi.raf.data.Entry
import com.lexi.raf.data.Prefs
import com.lexi.raf.data.Volume
import com.lexi.raf.data.crumbs
import com.lexi.raf.data.listDir
import com.lexi.raf.data.meta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Çift panel: iki klasör aynı anda açık (dikeyde alt alta, yatayda yan yana).
 * Etkin panelde seçilenler tek dokunuşla karşı panele kopyalanır ya da taşınır.
 */
@Composable
fun DualScreen(
    startA: File, startB: File, vols: List<Volume>, prefs: Prefs, refresh: Int,
    onClose: () -> Unit,
    onOpenFile: (File) -> Unit,
    onTransfer: (files: List<File>, dest: File, move: Boolean) -> Unit,
    onDelete: (List<File>) -> Unit,
) {
    var pathA by rememberSaveable { mutableStateOf(startA.path) }
    var pathB by rememberSaveable { mutableStateOf(startB.path) }
    var active by rememberSaveable { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    fun activate(i: Int) { if (active != i) { active = i; selected = emptySet() } }

    @Composable
    fun pane(i: Int, modifier: Modifier) {
        val path = if (i == 0) pathA else pathB
        Pane(
            dir = File(path), vols = vols, prefs = prefs, refresh = refresh,
            active = active == i, selected = if (active == i) selected else emptySet(), modifier = modifier,
            onNavigate = { f -> activate(i); selected = emptySet(); if (i == 0) pathA = f.path else pathB = f.path },
            onOpenFile = { f -> activate(i); onOpenFile(f) },
            onToggle = { e -> activate(i); selected = if (e.file.path in selected) selected - e.file.path else selected + e.file.path },
        )
    }

    Column(Modifier.fillMaxSize()) {
        if (selected.isEmpty()) TopBar("Çift panel", onClose)
        else TopBar("${selected.size} seçildi · karşı panele", { selected = emptySet() })
        BackHandler(selected.isNotEmpty()) { selected = emptySet() }
        val area = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = if (selected.isEmpty()) 12.dp else 100.dp)
        if (landscape) Row(area, horizontalArrangement = Arrangement.spacedBy(10.dp)) { pane(0, Modifier.weight(1f)); pane(1, Modifier.weight(1f)) }
        else Column(area, verticalArrangement = Arrangement.spacedBy(10.dp)) { pane(0, Modifier.weight(1f)); pane(1, Modifier.weight(1f)) }
    }

    if (selected.isNotEmpty()) {
        val files = selected.map(::File)
        val dest = File(if (active == 0) pathB else pathA)
        ActionBar(listOf(
            BarAction("Kopyala", Ic.copy) { selected = emptySet(); onTransfer(files, dest, false) },
            BarAction("Taşı", Ic.move) { selected = emptySet(); onTransfer(files, dest, true) },
            BarAction("Sil", Ic.trash, danger = true) { selected = emptySet(); onDelete(files) },
        ))
    }
}

@Composable
private fun Pane(
    dir: File, vols: List<Volume>, prefs: Prefs, refresh: Int,
    active: Boolean, selected: Set<String>, modifier: Modifier,
    onNavigate: (File) -> Unit, onOpenFile: (File) -> Unit, onToggle: (Entry) -> Unit,
) {
    var items by remember { mutableStateOf<List<Entry>?>(null) }
    var denied by remember { mutableStateOf(false) }
    LaunchedEffect(dir.path, prefs.showHidden, prefs.sort, refresh) {
        val r = withContext(Dispatchers.IO) { listDir(dir, prefs.showHidden, prefs.sort) }
        denied = r == null; items = r ?: emptyList()
    }
    val path = crumbs(dir, vols)
    val volIndex = vols.indexOfFirst { it.root.path == dir.path }
    val atRoot = volIndex >= 0
    Column(modifier.fillMaxSize().glass(22.dp, line = if (active) C.accent else C.glassLine)) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 14.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                // Kökte: birden çok birim varsa sıradaki birime geç (dahili → SD kart → USB)
                atRoot && vols.size > 1 -> Box(Modifier.size(44.dp).tap(22.dp) { onNavigate(vols[(volIndex + 1) % vols.size].root) }, contentAlignment = Alignment.Center) { Glyph(Ic.sort, C.soft, size = 20.dp) }
                atRoot || dir.parentFile == null -> Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Glyph(Ic.home, C.faint, size = 20.dp) }
                else -> Box(Modifier.size(44.dp).tap(22.dp) { onNavigate(dir.parentFile!!) }, contentAlignment = Alignment.Center) { Glyph(Ic.back, C.text, size = 20.dp) }
            }
            Text(
                path.takeLast(2).joinToString(" › ") { it.label }.let { if (path.size > 2) "… › $it" else it },
                style = T.small.copy(color = if (active) C.text else C.muted, fontWeight = T.bodyM.fontWeight),
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            items?.let { Text("${it.size}", style = T.tiny) }
        }
        val list = items
        when {
            list == null -> {}
            denied -> Text("Bu klasör okunamıyor", style = T.small, modifier = Modifier.padding(16.dp))
            list.isEmpty() -> Text("Bu klasör boş", style = T.small, modifier = Modifier.padding(16.dp))
            else -> LazyColumn(contentPadding = PaddingValues(start = 4.dp, end = 4.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(list, key = { it.file.path }) { e ->
                    ItemRow(
                        e.isDir, e.ext, e.name, e.meta(), selecting = selected.isNotEmpty(), selected = e.file.path in selected,
                        onLong = { onToggle(e) },
                    ) {
                        when {
                            selected.isNotEmpty() -> onToggle(e)
                            e.isDir -> onNavigate(e.file)
                            else -> onOpenFile(e.file)
                        }
                    }
                }
            }
        }
    }
}
