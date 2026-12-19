package com.lexi.raf.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.lexi.raf.data.NetConn
import com.lexi.raf.data.NetType
import com.lexi.raf.data.RemoteEntry
import com.lexi.raf.data.RemoteFs
import com.lexi.raf.data.dateText
import com.lexi.raf.data.extOf
import com.lexi.raf.data.netError
import com.lexi.raf.data.netProblem
import com.lexi.raf.data.openFs
import com.lexi.raf.data.parentPath
import com.lexi.raf.data.joinPath
import com.lexi.raf.data.sortRemote
import com.lexi.raf.sizeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.lexi.raf.data.listShares
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.concurrent.thread

const val IC_NET = "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM3 12h18M12 3c2.5 2.5 3.8 5.5 3.8 9s-1.3 6.5-3.8 9c-2.5-2.5-3.8-5.5-3.8-9s1.3-6.5 3.8-9z"

/** Kayıtlı ağ konumları (SMB ve FTP). */
@Composable
fun NetScreen(
    nets: List<NetConn>, onBack: () -> Unit, onAdd: () -> Unit, onOpen: (NetConn) -> Unit, onMore: (NetConn) -> Unit,
    shareOn: Boolean, shareAddr: String?, shareErr: String?, onToggleShare: () -> Unit, onCopy: (String) -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Ağ ve paylaşım", onBack)
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 180.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.fillMaxWidth().glass(22.dp).padding(horizontal = 16.dp)) {
                    Switch("Wi-Fi ile paylaş", "Aynı ağdaki bilgisayardan dosyalarına eriş", shareOn, onToggleShare)
                    if (shareOn) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(C.divider))
                        Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            when {
                                shareErr != null -> Text(shareErr, style = T.small.copy(color = C.danger))
                                shareAddr == null -> Text("Başlatılıyor…", style = T.small)
                                else -> {
                                    Text("Bilgisayarının tarayıcısına bu adresi yaz", style = T.small)
                                    Row(Modifier.tap(12.dp) { onCopy(shareAddr) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(shareAddr, style = T.h1s, maxLines = 2, modifier = Modifier.weight(1f, fill = false))
                                        Glyph(Ic.copy, C.muted, size = 18.dp)
                                    }
                                    Text("Paylaşım, anahtarı kapatana kadar açık kalır.", style = T.small)
                                }
                            }
                        }
                    }
                }
            }
            item { Text("Ağ konumları", style = T.section, modifier = Modifier.padding(start = 4.dp, top = 10.dp)) }
            item {
                Column(Modifier.fillMaxWidth().glass(22.dp).padding(horizontal = 16.dp)) {
                    nets.forEachIndexed { i, c ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(C.divider))
                        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                Modifier.weight(1f).heightIn(min = 64.dp).tap(0.dp) { onOpen(c) },
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Glyph(FileIc.pc, C.text, size = 20.dp)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(c.title, style = T.bodyM, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(c.address, style = T.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Box(Modifier.size(40.dp).tap(20.dp) { onMore(c) }, contentAlignment = Alignment.Center) { Glyph(Ic.more, C.muted, stroke = 2.6f) }
                        }
                    }
                    if (nets.isNotEmpty()) Box(Modifier.fillMaxWidth().height(1.dp).background(C.divider))
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).tap(0.dp, onAdd),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Glyph("M12 5v14M5 12h14", C.accent, size = 20.dp)
                        Text("Konum ekle", style = T.bodyM.copy(color = C.accent, fontWeight = FontWeight.SemiBold))
                    }
                }
            }
            if (nets.isEmpty()) item { Text("Bilgisayarındaki paylaşılan klasörü (SMB) ya da bir FTP sunucusunu ekleyebilirsin.", style = T.small, modifier = Modifier.padding(horizontal = 4.dp)) }
        }
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, password: Boolean = false, number: Boolean = false, hint: String = "") {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = T.tiny)
        Box(Modifier.fillMaxWidth().height(48.dp).glass(14.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty() && hint.isNotEmpty()) Text(hint, style = T.body.copy(color = C.faint))
            BasicTextField(
                value, onChange, singleLine = true, textStyle = T.body, cursorBrush = SolidColor(C.accent),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else if (number) KeyboardType.Number else KeyboardType.Uri, autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Ağ konumu ekleme ve düzenleme penceresi. */
@Composable
fun NetFormDialog(initial: NetConn?, onDismiss: () -> Unit, onSave: (NetConn) -> Unit) {
    var type by remember { mutableStateOf(initial?.type ?: NetType.SMB) }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var host by remember { mutableStateOf(initial?.host ?: "") }
    var port by remember { mutableStateOf((initial?.port ?: NetType.SMB.port).toString()) }
    var share by remember { mutableStateOf(initial?.share ?: "") }
    var user by remember { mutableStateOf(initial?.user ?: "") }
    var pass by remember { mutableStateOf(initial?.pass ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var shares by remember { mutableStateOf<List<String>?>(null) }
    var finding by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().glass(28.dp, fill = C.dialog, line = C.glassLine).padding(22.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (initial == null) "Ağ konumu ekle" else "Ağ konumunu düzenle", style = T.h2.copy(fontSize = T.h2.fontSize * 19 / 16))
            Row(Modifier.background(C.glass, RoundedCornerShape(16.dp)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                NetType.entries.forEach { t ->
                    val on = t == type
                    Box(
                        Modifier.weight(1f).height(44.dp).background(if (on) C.accent else Color.Transparent, RoundedCornerShape(13.dp))
                            .tap(13.dp) { if (port == type.port.toString()) port = t.port.toString(); type = t },
                        contentAlignment = Alignment.Center,
                    ) { Text(t.label, style = T.bodyM.copy(color = if (on) C.onAccent else C.text)) }
                }
            }
            Field("Ad (isteğe bağlı)", name, { name = it }, hint = "Ev bilgisayarı")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field("Sunucu", host, { host = it.trim() }, Modifier.weight(1f), hint = "192.168.1.10")
                Field("Port", port, { port = it.filter(Char::isDigit).take(5) }, Modifier.weight(0.45f), number = true)
            }
            Field("Kullanıcı adı", user, { user = it }, hint = if (type == NetType.SMB) "Boşsa misafir" else "Boşsa anonim")
            Field("Şifre", pass, { pass = it }, password = true)
            if (type == NetType.SMB) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field("Paylaşım adı", share, { share = it }, Modifier.weight(1f), hint = "Belgeler")
                    Box(
                        Modifier.height(48.dp).glass(14.dp).tap(14.dp) {
                            error = netProblem(type, host, port, "x")
                            if (error == null && !finding) {
                                finding = true; shares = null
                                scope.launch {
                                    val r = withContext(Dispatchers.IO) { runCatching { listShares(NetConn("", type, "", host.trim(), port.toInt(), "", user.trim(), pass)) } }
                                    finding = false
                                    r.onSuccess { shares = it; if (it.isEmpty()) error = "Bu sunucuda paylaşım bulunamadı" }.onFailure { error = netError(it) }
                                }
                            }
                        }.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(if (finding) "Aranıyor…" else "Bul", style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13)) }
                }
                shares?.takeIf { it.isNotEmpty() }?.let { list ->
                    Column(Modifier.fillMaxWidth().glass(14.dp).padding(vertical = 4.dp)) {
                        list.forEach { sh ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).tap(10.dp) { share = sh; shares = null }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(sh, style = T.body.copy(color = if (sh == share) C.accent else C.text), modifier = Modifier.weight(1f))
                                if (sh == share) Glyph(Ic.check, C.accent, size = 18.dp, stroke = 2.2f)
                            }
                        }
                    }
                }
            }
            if (type == NetType.FTP) Text("FTP şifreyi ve dosyaları ağda şifrelemeden gönderir; yalnızca güvendiğin ağda kullan.", style = T.tiny)
            error?.let { Text(it, style = T.small.copy(color = C.danger)) }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(50.dp).glass(16.dp).tap(16.dp, onDismiss), contentAlignment = Alignment.Center) { Text("Vazgeç", style = T.bodyM) }
                Box(
                    Modifier.weight(1f).height(50.dp).background(C.ink, RoundedCornerShape(16.dp)).tap(16.dp) {
                        error = netProblem(type, host, port, share)
                        if (error == null) onSave(
                            NetConn(initial?.id ?: System.currentTimeMillis().toString(), type, name.trim(), host.trim(), port.toInt(), if (type == NetType.SMB) share.trim() else "", user.trim(), pass)
                        )
                    },
                    contentAlignment = Alignment.Center,
                ) { Text("Kaydet", style = T.bodyM.copy(color = C.onAccent, fontWeight = FontWeight.SemiBold)) }
            }
        }
    }
}

private sealed class RemoteState {
    data object Loading : RemoteState()
    data class Failed(val message: String) : RemoteState()
    data class Ready(val items: List<RemoteEntry>) : RemoteState()
}

/** Uzak klasörde gezinme: dokununca aç, basılı tutup seçerek indir, kopyalanmış yerel dosyaları buraya yükle. */
@Composable
fun RemoteScreen(
    conn: NetConn, clipCount: Int, refresh: Int,
    onBack: () -> Unit,
    onOpenFile: (dirPath: String, entry: RemoteEntry) -> Unit,
    onDownload: (dirPath: String, entries: List<RemoteEntry>) -> Unit,
    onUpload: (dirPath: String) -> Unit,
    onCancelClip: () -> Unit,
    onDelete: (dirPath: String, entries: List<RemoteEntry>) -> Unit,
    onRename: (dirPath: String, entry: RemoteEntry) -> Unit,
    onMkdir: (dirPath: String) -> Unit,
    backEnabled: Boolean,
) {
    var path by rememberSaveable(conn.id) { mutableStateOf<String?>(null) }
    var state by remember(conn.id) { mutableStateOf<RemoteState>(RemoteState.Loading) }
    var selected by remember(conn.id) { mutableStateOf<Set<String>>(emptySet()) }
    var retry by remember { mutableIntStateOf(0) }
    val holder = remember(conn) { arrayOfNulls<RemoteFs>(1) }
    val lock = remember(conn) { Mutex() }

    DisposableEffect(conn) { onDispose { val fs = holder[0]; holder[0] = null; if (fs != null) thread { runCatching { fs.close() } } } }

    LaunchedEffect(conn, path, retry, refresh) {
        state = RemoteState.Loading
        val p = path
        val result = withContext(Dispatchers.IO) {
            lock.withLock {
                try {
                    val fs = holder[0] ?: openFs(conn).also { holder[0] = it }
                    if (p == null) fs.home else RemoteState.Ready(sortRemote(fs.list(p)))
                } catch (e: Exception) {
                    runCatching { holder[0]?.close() }; holder[0] = null
                    RemoteState.Failed(netError(e))
                }
            }
        }
        if (result is String) path = result else state = result as RemoteState
    }

    val cur = path ?: ""
    fun up() { if (selected.isNotEmpty()) selected = emptySet() else if (cur.isEmpty()) onBack() else path = parentPath(cur) }
    BackHandler(backEnabled) { up() }

    val items = (state as? RemoteState.Ready)?.items.orEmpty()
    Column(Modifier.fillMaxSize()) {
        if (selected.isEmpty()) TopBar(conn.title, ::up) else TopBar("${selected.size} seçildi", { selected = emptySet() }) {
            Box(Modifier.height(44.dp).tap(22.dp) { selected = if (selected.size == items.size) emptySet() else items.map { it.name }.toSet() }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                Text("Tümü", style = T.bodyM.copy(color = C.accent, fontWeight = FontWeight.SemiBold, fontSize = T.small.fontSize * 14 / 13))
            }
        }
        Text(
            (listOf(if (conn.type == NetType.SMB) conn.share else conn.host) + cur.split('/').filter { it.isNotEmpty() }).joinToString(" › "),
            style = T.small.copy(fontWeight = T.bodyM.fontWeight), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 24.dp, end = 20.dp, top = 14.dp, bottom = 8.dp),
        )
        when (val s = state) {
            RemoteState.Loading -> Text("Bağlanıyor…", style = T.small, modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp))
            is RemoteState.Failed -> EmptyState(Ic.warn, C.danger, "Bağlanılamadı", s.message, "Yeniden dene") { retry++ }
            is RemoteState.Ready -> if (s.items.isEmpty()) EmptyState(Ic.folder, C.accent, "Bu klasör boş", "Kopyaladığın dosyaları buraya yükleyebilirsin.")
            else LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 180.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(s.items, key = { it.name }) { e ->
                    fun toggle() { selected = if (e.name in selected) selected - e.name else selected + e.name }
                    ItemRow(
                        e.isDir, if (e.isDir) "" else extOf(e.name), e.name,
                        if (e.isDir) "Klasör" else listOfNotNull(sizeText(e.size), if (e.modified > 0) dateText(e.modified) else null).joinToString(" · "),
                        selecting = selected.isNotEmpty(), selected = e.name in selected, onLong = ::toggle,
                    ) {
                        when {
                            selected.isNotEmpty() -> toggle()
                            e.isDir -> path = joinPath(cur, e.name)
                            else -> onOpenFile(cur, e)
                        }
                    }
                }
            }
        }
    }

    when {
        selected.isNotEmpty() -> ActionBar(listOf(
            BarAction("İndir", Ic.downloads) { val picked = items.filter { it.name in selected }; selected = emptySet(); onDownload(cur, picked) },
            BarAction("Yeniden adlandır", Ic.rename) { items.singleOrNull { it.name in selected }?.let { selected = emptySet(); onRename(cur, it) } },
            BarAction("Sil", Ic.trash, danger = true) { val picked = items.filter { it.name in selected }; selected = emptySet(); onDelete(cur, picked) },
        ).filter { it.label != "Yeniden adlandır" || selected.size == 1 })
        clipCount > 0 && state is RemoteState.Ready -> PasteBar("$clipCount öğe yüklenecek", "Buraya yükle", onCancelClip) { onUpload(cur) }
        state is RemoteState.Ready -> Fab { onMkdir(cur) }
    }
}
