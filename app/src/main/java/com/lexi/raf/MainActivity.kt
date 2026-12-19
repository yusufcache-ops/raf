package com.lexi.raf

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.lexi.raf.work.Jobs
import android.content.ClipData
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import com.lexi.raf.data.Clash
import com.lexi.raf.data.Entry
import com.lexi.raf.data.Ops
import com.lexi.raf.data.Trash
import com.lexi.raf.data.Filter
import com.lexi.raf.data.matches
import com.lexi.raf.data.searchFiles
import com.lexi.raf.data.categoryFiles
import com.lexi.raf.data.biggestFiles
import com.lexi.raf.data.sortEntries
import com.lexi.raf.ui.StorageScreen
import com.lexi.raf.ui.ViewerScreen
import com.lexi.raf.ui.AppsScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.lexi.raf.ui.NetScreen
import com.lexi.raf.ui.NetFormDialog
import com.lexi.raf.ui.RemoteScreen
import com.lexi.raf.data.NetConn
import com.lexi.raf.data.NetOps
import com.lexi.raf.data.NetType
import com.lexi.raf.data.PreviewKind
import com.lexi.raf.data.RandomSource
import com.lexi.raf.ui.StreamScreen
import com.lexi.raf.ui.ArchiveScreen
import com.lexi.raf.ui.CleanScreen
import com.lexi.raf.ui.CleanResult
import com.lexi.raf.ui.Fact
import com.lexi.raf.data.Props
import com.lexi.raf.data.queryFiles
import com.lexi.raf.data.Clean
import com.lexi.raf.data.TextFiles
import com.lexi.raf.data.Incoming
import com.lexi.raf.data.Receive
import com.lexi.raf.data.mimeMatches
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.widget.Toast
import com.lexi.raf.ui.TagColors
import com.lexi.raf.data.ContentSearch
import com.lexi.raf.data.contentCandidates
import kotlinx.coroutines.ensureActive
import com.lexi.raf.data.Arc
import com.lexi.raf.data.ArcPasswordException
import androidx.compose.runtime.key
import com.lexi.raf.data.RemoteEntry
import com.lexi.raf.data.joinPath
import com.lexi.raf.data.netError
import com.lexi.raf.data.openFs
import java.io.IOException
import com.lexi.raf.data.AppInfo
import com.lexi.raf.data.installedApps
import com.lexi.raf.data.apkFileName
import com.lexi.raf.data.entryOf
import com.lexi.raf.data.previewKind
import com.lexi.raf.ui.TrashScreen
import com.lexi.raf.data.dateText
import com.lexi.raf.ui.ActionBar
import com.lexi.raf.ui.AppDialog
import com.lexi.raf.ui.BarAction
import com.lexi.raf.ui.DetailActions
import com.lexi.raf.ui.DetailSheet
import com.lexi.raf.ui.Ic
import com.lexi.raf.ui.JobCard
import com.lexi.raf.ui.PasteBar
import com.lexi.raf.ui.ToastMsg
import kotlinx.coroutines.launch
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.lexi.raf.data.Category
import com.lexi.raf.data.MediaStats
import com.lexi.raf.data.Prefs
import com.lexi.raf.data.Sort
import com.lexi.raf.data.Volume
import com.lexi.raf.data.crumbs
import com.lexi.raf.data.listDir
import com.lexi.raf.data.mediaStats
import com.lexi.raf.data.volumes
import com.lexi.raf.ui.Backdrop
import com.lexi.raf.ui.BrowserScreen
import com.lexi.raf.ui.DirState
import com.lexi.raf.ui.HomeScreen
import com.lexi.raf.ui.NavPanel
import com.lexi.raf.ui.SendSheet
import com.lexi.raf.data.SendShare
import com.lexi.raf.ui.tagColor
import com.lexi.raf.ui.TagDialog
import com.lexi.raf.ui.SlideIn
import com.lexi.raf.ui.PopIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutVertically
import com.lexi.raf.ui.ApkSheet
import com.lexi.raf.ui.AdbSheet
import com.lexi.raf.data.Adb
import com.lexi.raf.data.AdbFs
import com.lexi.raf.work.AdbPair
import com.lexi.raf.update.ApkInstaller
import com.lexi.raf.ui.C
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.platform.LocalView
import com.lexi.raf.data.WebShare
import com.lexi.raf.ui.TRASH_KEY
import com.lexi.raf.data.extOf
import androidx.compose.ui.graphics.toArgb
import com.lexi.raf.ui.FileIc
import com.lexi.raf.ui.SelectPanel
import com.lexi.raf.ui.PanelHeight
import com.lexi.raf.ui.NavItem
import com.lexi.raf.ui.OptionSheet
import com.lexi.raf.ui.PermissionScreen
import com.lexi.raf.ui.RafTheme
import com.lexi.raf.ui.SearchScreen
import com.lexi.raf.ui.SettingsScreen
import com.lexi.raf.ui.SheetOption
import com.lexi.raf.ui.Tab
import com.lexi.raf.ui.Toast
import com.lexi.raf.ui.UpdateSheet
import com.lexi.raf.ui.UpdSheet
import com.lexi.raf.update.UpdateState
import com.lexi.raf.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

open class MainActivity : ComponentActivity() {
    private var hasAccess by mutableStateOf(false)
    private var resumeTick by mutableIntStateOf(0)
    private var incoming by mutableStateOf<Incoming?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT), SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        if (savedInstanceState == null) incoming = Incoming.from(intent)
        // Seçme ve kaydetme ekranları, açılış amacı tanınmazsa kapanır
        if ((this is PickActivity || this is ShareActivity) && incoming == null) { finish(); return }
        val prefs = Prefs(this)
        setContent {
            // Tema: Açık, Koyu ya da Sistemi izle
            val sysDark = isSystemInDarkTheme()
            val wantDark = when (prefs.theme) { 1 -> false; 2 -> true; else -> sysDark }
            if (C.dark != wantDark) C.dark = wantDark
            LaunchedEffect(C.dark) {
                val bar = if (C.dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(bar, bar)
            }
            RafTheme {
                run {
                    Backdrop {
                        if (hasAccess) App(
                            prefs, resumeTick, ::openAccessSettings,
                            incoming = incoming,
                            onIncomingHandled = { if (incoming is Incoming.OpenDir) incoming = null },
                            onPicked = ::returnPicked,
                            onCancel = { setResult(RESULT_CANCELED); finish() },
                            onSaved = { n ->
                                Toast.makeText(this, "$n öğe kaydedildi", Toast.LENGTH_SHORT).show()
                                finish()
                            },
                        ) else PermissionScreen(onGrant = ::openAccessSettings)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        Incoming.from(intent)?.let { incoming = it }
    }

    /** Seçilen dosyaları isteyen uygulamaya geri verir (okuma izniyle). */
    private fun returnPicked(files: List<File>) {
        val uris = files.map { FileProvider.getUriForFile(this, "$packageName.files", it) }
        if (uris.isEmpty()) return
        val data = Intent().setData(uris[0]).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        data.clipData = ClipData.newRawUri(null, uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        setResult(RESULT_OK, data)
        finish()
    }

    override fun onStart() { super.onStart(); Jobs.appVisible = true }
    override fun onStop() { Jobs.appVisible = false; super.onStop() }

    override fun onResume() {
        super.onResume()
        // İzin Ayarlar'dan verilip geri dönülünce ekran kendiliğinden değişir; klasörler yenilenir
        hasAccess = Environment.isExternalStorageManager()
        resumeTick++
        Updater.check()
    }

    private fun openAccessSettings() {
        val forApp = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
        try { startActivity(forApp) } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }
}

/** Başka bir uygulama dosya seçerken açılan Raf. */
class PickActivity : MainActivity()

/** Paylaş menüsünden "Raf'a kaydet" ile açılan Raf. */
class ShareActivity : MainActivity()

@Composable
private fun App(
    prefs: Prefs, resumeTick: Int, onAllow: () -> Unit,
    incoming: Incoming? = null,
    onIncomingHandled: () -> Unit = {},
    onPicked: (List<File>) -> Unit = {},
    onCancel: () -> Unit = {},
    onSaved: (Int) -> Unit = {},
) {
    val pick = incoming as? Incoming.Pick
    val save = incoming as? Incoming.Save
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(if (pick != null || save != null) Tab.FILES else Tab.HOME) }
    var dirPath by rememberSaveable { mutableStateOf<String?>(null) }
    var vols by remember { mutableStateOf<List<Volume>>(emptyList()) }
    var stats by remember { mutableStateOf<MediaStats?>(null) }
    var dirState by remember { mutableStateOf<DirState>(DirState.Loading) }
    var toast by remember { mutableStateOf<ToastMsg?>(null) }
    var sortSheet by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf(Updater.state) }
    var dismissedCode by rememberSaveable { mutableIntStateOf(0) }
    var updFailed by remember { mutableStateOf(false) }
    var updAsked by remember { mutableStateOf(false) }   // Ayarlar'dan elle denetlendi
    var refresh by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var clip by remember { mutableStateOf<Clip?>(null) }
    var detail by remember { mutableStateOf<Entry?>(null) }
    var dialog by remember { mutableStateOf<Dlg?>(null) }
    var clashAsk by remember { mutableStateOf<Pair<Clip, File>?>(null) }
    val notifAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var results by remember { mutableStateOf<List<Entry>?>(null) }
    var trashOpen by rememberSaveable { mutableStateOf(false) }
    var trashItems by remember { mutableStateOf<List<Trash.Item>?>(null) }
    var trashMenu by remember { mutableStateOf<Trash.Item?>(null) }
    var category by rememberSaveable { mutableStateOf<Category?>(null) }
    var storageOpen by rememberSaveable { mutableStateOf(false) }
    var big by remember { mutableStateOf<List<Entry>?>(null) }
    var origin by remember { mutableStateOf<NavOrigin?>(null) }
    // APK yükleme
    var apkFile by remember { mutableStateOf<File?>(null) }
    // Android/data erişimi (kablosuz ADB)
    var adbSheet by remember { mutableStateOf(false) }
    var zipAsk by remember { mutableStateOf<List<File>?>(null) }
    var adbBusy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { Adb.init(ctx) }
    // Raf dışında silinmiş dosyaların etiket ve favorileri de temizlensin
    LaunchedEffect(resumeTick) { withContext(Dispatchers.IO) { prefs.pruneMissing() } }
    var apkInfo by remember { mutableStateOf<ApkInstaller.Info?>(null) }
    var apkBusy by remember { mutableStateOf(false) }
    var favOpen by rememberSaveable { mutableStateOf(false) }
    var tagOpen by rememberSaveable { mutableStateOf<Int?>(null) }
    var inside by rememberSaveable { mutableStateOf(false) }
    var contentStatus by remember { mutableStateOf<String?>(null) }
    var appsOpen by rememberSaveable { mutableStateOf(false) }
    var netOpen by rememberSaveable { mutableStateOf(false) }
    var netConn by remember { mutableStateOf<NetConn?>(null) }
    var netMenu by remember { mutableStateOf<NetConn?>(null) }
    var netForm by remember { mutableStateOf<NetConn?>(null) }
    var netFormOpen by remember { mutableStateOf(false) }
    var stream by remember { mutableStateOf<StreamReq?>(null) }
    var arcPw by remember { mutableStateOf<Map<String, String>>(emptyMap()) } // arşiv şifreleri yalnızca bellekte tutulur
    var moreSheet by remember { mutableStateOf(false) }
    var createSheet by remember { mutableStateOf(false) }
    var gallery by remember { mutableStateOf<List<File>>(emptyList()) }
    var cleanOpen by rememberSaveable { mutableStateOf(false) }
    var cleanResult by remember { mutableStateOf<CleanResult?>(null) }
    var cleanStatus by remember { mutableStateOf("") }
    var cleanSel by remember { mutableStateOf<Set<String>>(emptySet()) }
    var cleanRescan by remember { mutableIntStateOf(0) }
    var cleanTrashSize by remember { mutableStateOf(0L) }
    var tagsSheet by remember { mutableStateOf(false) }
    var extraFacts by remember { mutableStateOf<List<Fact>>(emptyList()) }
    var sha by remember { mutableStateOf<Pair<String, String>?>(null) } // yol -> özet
    var arcs by remember { mutableStateOf<List<File>>(emptyList()) } // açık arşivler; iç içe arşivde sonuncusu görünür
    var apps by remember { mutableStateOf<List<AppInfo>?>(null) }
    var appMenu by remember { mutableStateOf<AppInfo?>(null) }
    var viewer by remember { mutableStateOf<File?>(null) }

    DisposableEffect(Unit) {
        val l: (UpdateState) -> Unit = { n ->
            if (update is UpdateState.Downloading && n is UpdateState.Available) updFailed = true
            update = n
        }
        Updater.listeners += l
        onDispose { Updater.listeners -= l }
    }
    LaunchedEffect(resumeTick, refresh) {
        vols = withContext(Dispatchers.IO) { volumes(ctx) }
        stats = withContext(Dispatchers.IO) { mediaStats(ctx) }
        val roots = vols.map { it.root }
        trashItems = withContext(Dispatchers.IO) { Trash.purgeOld(roots); Trash.list(roots) }
    }
    LaunchedEffect(query, filter, inside, prefs.showHidden, refresh) {
        contentStatus = null
        if (inside) {
            // Dosyaların içinde arama: aday dosyalar sırayla taranır, bulunanlar geldikçe listelenir
            val q = query.trim()
            if (q.length < 3) { results = emptyList(); contentStatus = if (q.isEmpty()) null else "En az 3 harf yaz"; return@LaunchedEffect }
            results = emptyList(); contentStatus = "Dosyalar taranıyor…"
            delay(400)
            withContext(Dispatchers.IO) {
                val cands = contentCandidates(ctx, prefs.showHidden).filter { filter == Filter.ALL || filter.matches(it.name, 0, false) }
                val found = ArrayList<Entry>()
                for ((i, e) in cands.withIndex()) {
                    ensureActive()
                    if (ContentSearch.contains(e.file, q)) { found += e; results = found.toList() }
                    if (i % 20 == 0) contentStatus = "Taranıyor ${i + 1} / ${cands.size} · ${found.size} sonuç"
                    if (found.size >= 100) break
                }
                contentStatus = "${found.size}${if (found.size >= 100) "+" else ""} sonuç · ${cands.size} dosya tarandı"
            }
            return@LaunchedEffect
        }
        if (query.isBlank() && filter == Filter.ALL) { results = emptyList(); return@LaunchedEffect }
        results = null
        delay(250)
        results = withContext(Dispatchers.IO) { searchFiles(ctx, query, filter, prefs.showHidden) }
    }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { File(ctx.cacheDir, "arsiv").deleteRecursively() } }
    LaunchedEffect(toast) { if (toast != null) { delay(if (toast?.undo != null) 5000 else 2500); toast = null } }

    val internalRoot = vols.firstOrNull()?.root ?: Environment.getExternalStorageDirectory()
    // Wi-Fi ile paylaşım: anahtar açıkken sunucu çalışır, ekran açık tutulur
    var shareOn by remember { mutableStateOf(false) }
    var shareAddr by remember { mutableStateOf<String?>(null) }
    var shareErr by remember { mutableStateOf<String?>(null) }
    val shareView = LocalView.current
    LaunchedEffect(shareOn) {
        shareAddr = null; shareErr = null
        if (!shareOn) return@LaunchedEffect
        var server: WebShare? = null
        try {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val ip = WebShare.localIp() ?: return@runCatching null
                    val sv = runCatching { WebShare(internalRoot, WebShare.newToken(), 8080) }.getOrElse { WebShare(internalRoot, WebShare.newToken(), 0) }
                    server = sv
                    "http://$ip:${sv.port}/${sv.token}"
                }
            }
            r.onSuccess { if (it == null) shareErr = "Wi-Fi'a bağlı değilsin. Telefonu bilgisayarla aynı ağa bağla ya da hotspot aç." else shareAddr = it }
                .onFailure { shareErr = "Paylaşım başlatılamadı: ${it.message ?: "bilinmeyen hata"}" }
            shareView.keepScreenOn = true
            var seen = 0
            while (true) { delay(1000); val n = server?.uploads ?: 0; if (n != seen) { seen = n; refresh++ } }
        } finally {
            shareView.keepScreenOn = false
            val sv = server; if (sv != null) kotlin.concurrent.thread { sv.close() }
        }
    }
    // Wi-Fi ile gönderme: seçilen dosyalar için tek kullanımlık adres ve QR
    var sendFiles by remember { mutableStateOf<List<File>?>(null) }
    var sendAddr by remember { mutableStateOf<String?>(null) }
    var sendErr by remember { mutableStateOf<String?>(null) }
    var sendCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(sendFiles) {
        sendAddr = null; sendErr = null; sendCount = 0
        val fs = sendFiles ?: return@LaunchedEffect
        var server: SendShare? = null
        try {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val ip = WebShare.localIp() ?: return@runCatching null
                    val sv = runCatching { SendShare(fs, WebShare.newToken(), 8090) }.getOrElse { SendShare(fs, WebShare.newToken(), 0) }
                    server = sv
                    "http://$ip:${sv.port}/${sv.token}"
                }
            }
            r.onSuccess { if (it == null) sendErr = "Wi-Fi'a bağlı değilsin. Telefonu karşı cihazla aynı ağa bağla ya da hotspot aç." else sendAddr = it }
                .onFailure { sendErr = "Başlatılamadı: ${it.message ?: "bilinmeyen hata"}" }
            shareView.keepScreenOn = true
            while (true) { delay(800); sendCount = server?.downloads ?: 0 }
        } finally {
            shareView.keepScreenOn = shareOn
            val sv = server; if (sv != null) kotlin.concurrent.thread { sv.close() }
        }
    }
    val dir = dirPath?.let(::File) ?: internalRoot
    fun volRootOf(f: File) = vols.firstOrNull { f.path == it.root.path || f.path.startsWith(it.root.path + "/") }?.root ?: internalRoot
    val volRoot = volRootOf(dir)

    LaunchedEffect(dir.path, category, favOpen, tagOpen, if (tagOpen != null) prefs.tags else null, prefs.favorites, prefs.showHidden, prefs.sort, prefs.sortRev, resumeTick, refresh, tab) {
        if (tab != Tab.FILES) return@LaunchedEffect
        if (dirState !is DirState.Ready) dirState = DirState.Loading
        val cat = category
        // Android/data, obb: yalnız kablosuz ADB ile; eşleşmişse sessizce bağlanmayı dener
        val restricted = tagOpen == null && !favOpen && cat == null && Adb.restricted(dir)
        if (restricted && Adb.state == Adb.State.OFF && Adb.paired) withContext(Dispatchers.IO) { Adb.connect(ctx) }
        if (restricted && Adb.state != Adb.State.ON) { dirState = DirState.AdbNeeded; return@LaunchedEffect }
        val items = withContext(Dispatchers.IO) {
            when {
                restricted -> runCatching { sortEntries(AdbFs.list(dir, prefs.showHidden), prefs.sort, rev = prefs.sortRev) }
                    .onFailure { toast = ToastMsg("Okunamadı: ${it.message ?: it.javaClass.simpleName}") }.getOrNull()
                tagOpen != null -> sortEntries(prefs.pathsWith(tagOpen!!).map(::File).filter { it.exists() }.map { entryOf(it, prefs.showHidden) }, prefs.sort, rev = prefs.sortRev)
                favOpen -> sortEntries(prefs.favorites.map(::File).filter { it.exists() }.map { entryOf(it, prefs.showHidden) }, prefs.sort, rev = prefs.sortRev)
                cat != null -> sortEntries(categoryFiles(ctx, cat, prefs.showHidden), prefs.sort, rev = prefs.sortRev)
                else -> listDir(dir, prefs.showHidden, prefs.sort, prefs.sortRev)
            }
        }
        dirState = when { items != null -> DirState.Ready(items); restricted -> DirState.AdbNeeded; else -> DirState.Denied }
    }
    LaunchedEffect(appsOpen, resumeTick) {
        if (appsOpen) apps = withContext(Dispatchers.IO) { installedApps(ctx) }
    }
    LaunchedEffect(storageOpen, refresh, prefs.showHidden) {
        if (storageOpen) big = withContext(Dispatchers.IO) { biggestFiles(ctx, prefs.showHidden) }
    }

    fun say(text: String, undo: (() -> Unit)? = null) { toast = ToastMsg(text, undo) }
    fun openDir(f: File) {
        // Favoriler, kategori, etiket ya da başka bir sekmeden açılan klasörden geri çıkınca oraya dönülür
        val virtual = tab != Tab.FILES || category != null || favOpen || tagOpen != null
        origin = if (virtual) NavOrigin(tab, favOpen, category, tagOpen, f.path) else origin
        dirState = DirState.Loading; selected = emptySet(); category = null; favOpen = false; tagOpen = null; dirPath = f.path; tab = Tab.FILES
    }
    fun openCategory(c: Category) { origin = null; dirState = DirState.Loading; selected = emptySet(); favOpen = false; tagOpen = null; category = c; tab = Tab.FILES }
    fun openFavs() { origin = null; dirState = DirState.Loading; selected = emptySet(); category = null; tagOpen = null; favOpen = true; tab = Tab.FILES }
    fun openTag(id: Int) { origin = null; dirState = DirState.Loading; selected = emptySet(); category = null; favOpen = false; tagOpen = id; tab = Tab.FILES }
    // Temizlik: açılınca (ve silmeden sonra) tara
    LaunchedEffect(cleanOpen, cleanRescan, refresh) {
        if (!cleanOpen) return@LaunchedEffect
        cleanResult = null; cleanStatus = "Boş klasörler aranıyor…"
        val root = internalRoot
        val empty = withContext(Dispatchers.IO) { Clean.emptyFolders(root) }
        cleanStatus = "Yinelenen dosyalar aranıyor…"
        val files = withContext(Dispatchers.IO) { queryFiles(ctx, null, null, "_size DESC", false, 200_000) { _, _, isDir, _ -> !isDir }.map { it.file } }
        val dupes = withContext(Dispatchers.IO) { Clean.duplicates(files) { p -> cleanStatus = "Yinelenen dosyalar aranıyor… %${(p * 100).toInt()}" } }
        // Büyük dosyalar: 50 MB ve üstü (en büyük 30); eski indirmeler: 90 günden eski, İndirilenler'de
        val bigFiles = files.filter { it.length() >= 50L * 1024 * 1024 }.take(30)
        val dl = File(root, "Download")
        val cutoff = System.currentTimeMillis() - 90L * 24 * 3600 * 1000
        val old = withContext(Dispatchers.IO) { dl.listFiles()?.filter { it.isFile && it.lastModified() < cutoff }?.sortedByDescending { it.length() }.orEmpty() }
        cleanTrashSize = withContext(Dispatchers.IO) { trashSizeOf(trashItems) }
        cleanResult = CleanResult(dupes, empty, bigFiles, old)
        cleanSel = emptySet()
        val save = dupes.sumOf { it[0].length() * (it.size - 1) }
        cleanStatus = if (dupes.isEmpty() && empty.isEmpty()) "Temizlenecek bir şey bulunamadı" else "${dupes.size} grup yinelenen dosya (${sizeText(save)}) · ${empty.size} boş klasör"
    }
    // Detay paneli: klasör boyutu, resim/medya bilgileri
    LaunchedEffect(detail?.file?.path) {
        extraFacts = emptyList()
        val e = detail ?: return@LaunchedEffect
        if (e.isDir) {
            extraFacts = listOf(Fact("Toplam boyut", "Hesaplanıyor…"))
            val st = withContext(Dispatchers.IO) { Props.folderStats(e.file) }
            extraFacts = listOf(Fact("Toplam boyut", "${sizeText(st.size)} · ${st.files} dosya, ${st.folders} klasör"))
        } else extraFacts = withContext(Dispatchers.IO) { Props.mediaFacts(e.file) }.map { Fact(it.first, it.second) }
    }
    // Ana ekran kısayolu: klasörü aç; dosyaysa klasörüne gidip dosyayı aç
    var pendingFile by remember { mutableStateOf<File?>(null) }
    LaunchedEffect(incoming) {
        val od = incoming as? Incoming.OpenDir ?: return@LaunchedEffect
        val f = File(od.path)
        val d = if (f.isFile) f.parentFile else f
        if (d != null && d.isDirectory) { dirState = DirState.Loading; selected = emptySet(); category = null; favOpen = false; tagOpen = null; dirPath = d.path; tab = Tab.FILES }
        if (f.isFile) pendingFile = f
        if (!f.exists()) say("Bulunamadı: ${f.name}")
        onIncomingHandled()
    }
    /** Önizlenebilen dosyayı uygulama içinde, diğerlerini uygun uygulamayla açar. */
    fun openAny(f: File) {
        if (pick == null && Adb.restricted(f)) {
            // Kısıtlı klasördeki dosya önce Raf'ın önbelleğine çekilir, sonra normal açılır
            say("Açılıyor…")
            scope.launch {
                withContext(Dispatchers.IO) { runCatching { AdbFs.fetch(ctx, f) } }
                    .onSuccess { openAny(it) }.onFailure { say(it.message ?: "Açılamadı") }
            }
            return
        }
        when {
            pick != null -> when {
                !mimeMatches(f.name, pick.mimes) -> say("Bu dosya türü istenmiyor")
                pick.multiple -> selected = if (f.path in selected) selected - f.path else selected + f.path
                else -> onPicked(listOf(f))
            }
            f.extension.lowercase() == "apk" || ApkInstaller.isBundle(f) -> { apkFile = f; apkInfo = null; scope.launch { apkInfo = withContext(Dispatchers.IO) { runCatching { ApkInstaller.info(ctx, f) }.getOrNull() } } }
            f.extension.lowercase() in Ops.archiveExts -> arcs = arcs + f
            previewKind(f.name) == PreviewKind.IMAGE -> {
                // Aynı klasördeki resimler arasında kaydırarak geçilebilsin
                viewer = f; gallery = listOf(f)
                scope.launch {
                    gallery = withContext(Dispatchers.IO) {
                        val all = listDir(f.parentFile ?: f, prefs.showHidden, prefs.sort, prefs.sortRev).orEmpty()
                            .filter { !it.isDir && previewKind(it.name) == PreviewKind.IMAGE }.map { it.file }
                        if (all.any { it.path == f.path }) all else listOf(f)
                    }
                }
            }
            previewKind(f.name) != null -> { viewer = f; gallery = emptyList() }
            else -> openFile(ctx, f)?.let { say(it) }
        }
    }
    LaunchedEffect(pendingFile) { pendingFile?.let { pendingFile = null; openAny(it) } }

    /** Arka planda bir işlem çalıştırır; ilerleme kartını gösterir, bitince listeyi yeniler. */
    fun runJob(label: String, block: suspend ((Float) -> Unit) -> Unit) {
        // Bildirim izni bir kez sorulur; verilmezse işler yine arka planda sürer, yalnızca bildirim görünmez
        if (Build.VERSION.SDK_INT >= 33 && !prefs.askedNotif && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            prefs.markAskedNotif(); notifAsk.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val ok = Jobs.run(ctx, label, block) { err -> if (err != null) say(err.message ?: "İşlem tamamlanamadı"); refresh++ }
        if (!ok) say("Önce süren işlemin bitmesini bekle")
    }

    /** Ağ işi: hataları anlaşılır mesaja çevirir. */
    fun netJob(label: String, block: suspend ((Float) -> Unit) -> Unit) =
        runJob(label) { prog -> try { block(prog) } catch (e: Exception) { throw IOException(netError(e)) } }

    /** Arşiv işi: şifre gerekiyorsa ya da tutmadıysa sorar, girilince aynı işi yeniden dener. */
    fun arcJob(a: File, label: String, block: suspend (pw: String?, prog: (Float) -> Unit) -> Unit) {
        runJob(label) { prog ->
            try { block(arcPw[a.path], prog) }
            catch (e: ArcPasswordException) { dialog = Dlg.ArcPassword(a, e.wrong) { arcJob(a, label, block) } }
        }
    }

    fun deleteNow(files: List<File>) {
        selected = emptySet(); detail = null
        val (locked, normal) = files.partition { Adb.restricted(it) }
        runJob(if (normal.isEmpty()) "Siliniyor" else "Çöpe taşınıyor") {
            // Bildirim gösterilmez; yanlışlıkla silinen çöp kutusundan geri yüklenebilir
            normal.groupBy { volRootOf(it) }.forEach { (root, fs) -> Trash.move(fs, root) }
            // Android/data, obb: çöp kutusu yok, kalıcı silinir (onay her zaman sorulur)
            AdbFs.delete(locked)
            // Silinenler etiket ve favori listelerinde kalmasın
            withContext(Dispatchers.Main) { prefs.forgetPaths(files.map { it.path }) }
        }
    }
    fun askDelete(files: List<File>) {
        if (files.isEmpty()) return
        if (prefs.askDelete || files.any { Adb.restricted(it) }) dialog = Dlg.Delete(files) else deleteNow(files)
    }

    fun paste(c: Clip, dest: File, clash: Clash) {
        clip = null; clashAsk = null
        if (Adb.restricted(dest) || c.files.any { Adb.restricted(it) }) {
            // Kısıtlı klasöre ya da klasörden: ADB kabuğuyla; aynı adlı öğenin üzerine yazılmaz
            runJob(if (c.move) "Taşınıyor" else "Kopyalanıyor") { AdbFs.transfer(c.files, dest, c.move); say("${c.files.size} öğe ${if (c.move) "taşındı" else "kopyalandı"}") }
            return
        }
        runJob(if (c.move) "Taşınıyor" else "Kopyalanıyor") { prog ->
            val moved = ArrayList<Pair<String, String>>()
            val n = Ops.transfer(c.files, dest, c.move, clash, onMoved = { a, b -> moved += a.path to b.path }, progress = prog)
            withContext(Dispatchers.Main) { moved.forEach { (a, b) -> prefs.movePaths(a, b) } }
            say("$n öğe ${if (c.move) "taşındı" else "kopyalandı"}")
        }
    }
    /**
     * Kopyala/Taşı: öğeler panoya alınır ve gerçek bir klasöre geçilir (kategori, favori, arama ya da ana sayfadan
     * gelindiyse ilk öğenin klasörüne). Alttaki çubuktan hedef klasörde "Yapıştır" denir.
     */
    fun startClip(files: List<File>, move: Boolean) {
        if (files.isEmpty()) return
        clip = Clip(files, move); selected = emptySet()
        if (tab != Tab.FILES || category != null || favOpen || tagOpen != null) openDir(files[0].parentFile ?: internalRoot)
        say(if (move) "Hedef klasöre git, alttan \"Buraya taşı\"ya bas" else "Hedef klasöre git, alttan \"Yapıştır\"a bas")
    }

    fun startPaste() {
        val c = clip ?: return
        if (!Adb.restricted(dir) && c.files.none { Adb.restricted(it) } && Ops.clashes(c.files, dir).isNotEmpty()) clashAsk = c to dir else paste(c, dir, Clash.KEEP_BOTH)
    }

    fun zipOrUnzip(files: List<File>) {
        selected = emptySet(); detail = null
        val single = files.singleOrNull()
        if (single != null && single.isFile && single.extension.lowercase() in Ops.archiveExts) {
            arcJob(single, "Çıkarılıyor") { pw, prog -> val d = Ops.extract(single, pw, prog); say("${d.name} klasörüne çıkarıldı") }
        } else {
            zipAsk = files
        }
    }
    /** ZIP oluşturur; şifre verilirse AES-256 ile şifreler. */
    fun makeZip(files: List<File>, password: String?) {
        val single = files.singleOrNull()
        val parent = files.first().parentFile ?: dir
        val name = Ops.uniqueName(parent, (single?.let { if (it.isDirectory) it.name else it.nameWithoutExtension } ?: "Arşiv") + ".zip")
        runJob(if (password != null) "Şifreli sıkıştırılıyor" else "Sıkıştırılıyor") { prog ->
            if (password != null) Ops.zipEncrypted(files, File(parent, name), password, prog) else Ops.zip(files, File(parent, name), prog)
            say("$name oluşturuldu")
        }
    }

    fun goBack() {
        when {
            stream != null -> stream = null
            apkFile != null -> { if (!apkBusy) apkFile = null }
            sendFiles != null -> sendFiles = null
            viewer != null -> viewer = null
            arcs.isNotEmpty() -> arcs = arcs.dropLast(1)
            detail != null -> detail = null
            trashMenu != null -> trashMenu = null
            appMenu != null -> appMenu = null
            netMenu != null -> netMenu = null
            clashAsk != null -> clashAsk = null
            sortSheet -> sortSheet = false
            createSheet -> createSheet = false
            moreSheet -> moreSheet = false
            selected.isNotEmpty() -> selected = emptySet()
            tab == Tab.SETTINGS && trashOpen -> trashOpen = false
            tab == Tab.SETTINGS && netOpen -> { if (netConn != null) netConn = null else netOpen = false }
            tab == Tab.HOME && cleanOpen -> { cleanOpen = false; cleanSel = emptySet() }
            tagsSheet -> tagsSheet = false
            tab == Tab.SETTINGS && appsOpen -> appsOpen = false
            tab == Tab.HOME && storageOpen -> storageOpen = false
            tab == Tab.FILES && (category != null || favOpen || tagOpen != null) -> { category = null; favOpen = false; tagOpen = null; tab = Tab.HOME }
            tab == Tab.FILES && origin != null && dir.path == origin!!.entry && category == null && !favOpen && tagOpen == null -> {
                val o = origin!!; origin = null
                dirState = DirState.Loading; selected = emptySet()
                favOpen = o.fav; category = o.category; tagOpen = o.tag; tab = o.tab
            }
            tab == Tab.FILES && dir.path != volRoot.path && dir.parentFile != null -> openDir(dir.parentFile!!)
            else -> tab = Tab.HOME
        }
    }
    BackHandler(enabled = tab != Tab.HOME || apkFile != null || sendFiles != null || sortSheet || detail != null || clashAsk != null || selected.isNotEmpty() || trashMenu != null || storageOpen || viewer != null || appsOpen || appMenu != null || netOpen || netMenu != null || arcs.isNotEmpty() || moreSheet || createSheet || cleanOpen || tagsSheet) { goBack() }

    val readyItems = (dirState as? DirState.Ready)?.items.orEmpty()
    val selectedFiles = { readyItems.filter { it.file.path in selected }.map { it.file } }
    fun toggle(e: Entry) { selected = if (e.file.path in selected) selected - e.file.path else selected + e.file.path }

    val area = Modifier.fillMaxSize()
    Box(area) {
    run {
    // Sekme değişimi: 10 dp aşağıdan, ölçek 0,985, solarak (320 ms)
    val ease = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    AnimatedContent(
        tab, label = "sekme",
        transitionSpec = {
            (fadeIn(tween(320, easing = ease)) + slideInVertically(tween(320, easing = ease)) { (it * 0.012f).toInt().coerceAtLeast(24) } +
                scaleIn(tween(320, easing = ease), initialScale = 0.985f)) togetherWith fadeOut(tween(120))
        },
    ) { t ->
        when (t) {
            Tab.HOME -> SlideIn(if (cleanOpen) "temizlik" else if (storageOpen) "depolama" else "ana", if (cleanOpen) 2 else if (storageOpen) 1 else 0) {
            if (cleanOpen) CleanScreen(
                cleanResult, cleanStatus, cleanSel, internalRoot.path,
                trashCount = trashItems?.size ?: 0, trashSize = cleanTrashSize,
                onBack = { cleanOpen = false; cleanSel = emptySet() },
                onToggle = { k -> cleanSel = if (k in cleanSel) cleanSel - k else cleanSel + k },
                onOpen = { f -> if (f.isDirectory) openDir(f) else openAny(f) },
                onDeleteSelected = { dialog = Dlg.CleanDelete(cleanSel.filter { it != TRASH_KEY }.map(::File), TRASH_KEY in cleanSel) },
                onDeleteEmpty = { cleanResult?.empty?.takeIf { it.isNotEmpty() }?.let { dialog = Dlg.DeleteEmpty(it) } },
            )
            else if (storageOpen) StorageScreen(
                vol = vols.firstOrNull(), stats = stats, big = big,
                onBack = { storageOpen = false },
                onCategory = ::openCategory,
                onOpen = { openAny(it.file) },
                onMore = { detail = it },
                onClean = { cleanOpen = true },
            ) else HomeScreen(
                vols = vols, stats = stats,
                onSearch = { tab = Tab.SEARCH },
                onStorage = { storageOpen = true },
                onClean = { cleanOpen = true },
                onVolume = { openDir(it.root) },
                onCategory = ::openCategory,
                favCount = prefs.favorites.size,
                onFavs = ::openFavs,
                onApps = { appsOpen = true },
                netCount = prefs.nets.size,
                onNet = { netOpen = true },
                tags = prefs.tagList,
                tagCounts = prefs.tagList.associate { it.id to prefs.pathsWith(it.id).size },
                onNewTag = { dialog = Dlg.TagEdit(null, null) },
                onEditTag = { id -> dialog = Dlg.TagEdit(id, null) },
                onTag = ::openTag,
                onFile = { openAny(it) },
            )
            }
            Tab.FILES -> BrowserScreen(
                navKey = if (tagOpen != null) "#etiket$tagOpen" else if (favOpen) "#favori" else category?.let { "#" + it.name } ?: dir.path,
                tagDots = { path -> prefs.tags[path].orEmpty().sorted().mapNotNull { id -> prefs.tag(id)?.let { tagColor(it.color) } } },
                title = if (tagOpen != null) prefs.tag(tagOpen!!)?.name ?: "Etiket" else if (favOpen) "Favoriler" else category?.label ?: if (dir.path == volRoot.path) vols.firstOrNull { it.root.path == dir.path }?.name ?: dir.name else dir.name,
                crumbs = if (category != null || favOpen || tagOpen != null) emptyList() else crumbs(dir, vols),
                emptyText = if (tagOpen != null) "Bu etikette öğe yok" to "Bir öğenin ⋮ panelinden etiket ekleyebilirsin." else if (favOpen) "Henüz favori yok" to "Bir öğenin ⋮ panelindeki yıldıza dokunarak ekleyebilirsin." else "Dosya bulunamadı" to "Bu türde dosya yok.",
                state = dirState,
                sort = prefs.sort, sortRev = prefs.sortRev,
                onBack = ::goBack,
                onCrumb = { openDir(it.dir) },
                onSort = { sortSheet = true },
                onOpen = { e ->
                    when {
                        selected.isNotEmpty() -> toggle(e)
                        e.isDir -> openDir(e.file)
                        else -> openAny(e.file)
                    }
                },
                onAllow = onAllow,
                onAdb = { adbSheet = true },
                selected = selected,
                onLong = { toggle(it) },
                onMore = { detail = it },
                onStartSelect = { readyItems.firstOrNull()?.let { selected = emptySet(); toggle(it) } },
                onEndSelect = { selected = emptySet() },
                onSelectAll = { selected = if (selected.size == readyItems.size) emptySet() else readyItems.map { it.file.path }.toSet() },
            )
            Tab.SEARCH -> SearchScreen(
                query = query, onQuery = { query = it },
                filter = filter, onFilter = { filter = it },
                results = results, history = prefs.history,
                onSubmit = { prefs.addHistory(query) },
                onClearHistory = prefs::clearHistory,
                onOpen = { e -> prefs.addHistory(query); if (e.isDir) openDir(e.file) else openAny(e.file) },
                onMore = { detail = it },
                inside = inside, onInside = { inside = it }, status = contentStatus,
            )
            Tab.SETTINGS -> SlideIn(if (netOpen) (if (netConn != null) "uzak" else "ag") else if (appsOpen) "uygulamalar" else if (trashOpen) "cop" else "ayarlar", if (netOpen && netConn != null) 2 else if (netOpen || appsOpen || trashOpen) 1 else 0) {
            if (netOpen) {
                val nc = netConn
                if (nc == null) NetScreen(
                    prefs.nets, onBack = { netOpen = false }, onAdd = { netForm = null; netFormOpen = true }, onOpen = { netConn = it }, onMore = { netMenu = it },
                    shareOn = shareOn, shareAddr = shareAddr, shareErr = shareErr, onToggleShare = { shareOn = !shareOn }, onCopy = { copyText(ctx, it); say("Adres kopyalandı") },
                )
                else RemoteScreen(
                    conn = nc, clipCount = clip?.files?.size ?: 0, refresh = refresh,
                    onBack = { netConn = null },
                    onOpenFile = { dirPath, e ->
                        val kind = previewKind(e.name)
                        // SMB'de video ve ses indirilmeden, doğrudan sunucudan oynatılır
                        if (nc.type == NetType.SMB && (kind == PreviewKind.VIDEO || kind == PreviewKind.AUDIO)) stream = StreamReq(nc, joinPath(dirPath, e.name), e.name, e.size, kind == PreviewKind.VIDEO)
                        else netJob("Açılıyor") { prog ->
                            val out = File(ctx.cacheDir, "ag").apply { deleteRecursively(); mkdirs() }
                            openFs(nc).use { NetOps.download(it, dirPath, listOf(e), out, prog) }
                            openAny(File(out, e.name))
                        }
                    },
                    onDownload = { dirPath, entries ->
                        netJob("İndiriliyor") { prog ->
                            val n = openFs(nc).use { NetOps.download(it, dirPath, entries, File(internalRoot, "Download/Raf"), prog) }
                            say("$n öğe İndirilenler/Raf klasörüne indirildi")
                        }
                    },
                    onUpload = { dirPath ->
                        clip?.let { cl ->
                            clip = null
                            netJob("Yükleniyor") { prog ->
                                val n = openFs(nc).use { NetOps.upload(it, cl.files, dirPath, prog) }
                                say("$n öğe yüklendi")
                            }
                        }
                    },
                    onCancelClip = { clip = null },
                    onDelete = { dirPath, entries -> if (entries.isNotEmpty()) dialog = Dlg.NetDelete(nc, dirPath, entries) },
                    onRename = { dirPath, e -> dialog = Dlg.NetRename(nc, dirPath, e) },
                    onMkdir = { dirPath -> dialog = Dlg.NetMkdir(nc, dirPath) },
                    backEnabled = viewer == null && stream == null && arcs.isEmpty(),
                )
            }
            else if (appsOpen) AppsScreen(apps, onBack = { appsOpen = false }, onApp = { appMenu = it })
            else if (trashOpen) TrashScreen(trashItems, onBack = { trashOpen = false }, onEmpty = { dialog = Dlg.EmptyTrash }, onItem = { trashMenu = it })
                else SettingsScreen(prefs, update, trashItems?.size ?: 0, onSort = { sortSheet = true }, onInstall = { (update as? UpdateState.Available)?.let { dismissedCode = it.info.code }; Updater.install(ctx) }, onCheck = { updAsked = true; Updater.check(force = true) }, onTrash = { trashOpen = true }, onApps = { appsOpen = true }, onNet = { netOpen = true }, onTags = { tagsSheet = true }, onAdb = { adbSheet = true })
            }
        }
    }

    }
    }

    val c = clip
    // Alt panel türü; değişince yeni panel aşağıdan kayarak gelir
    val panelMode = when {
        tab == Tab.SETTINGS && netOpen && netConn != null -> 0
        tab == Tab.FILES && selected.isNotEmpty() -> 1
        tab == Tab.FILES && c != null && category == null && !favOpen && tagOpen == null -> 2
        pick != null && tab == Tab.FILES -> 3
        save != null && tab == Tab.FILES && category == null && !favOpen && tagOpen == null -> 4
        else -> 5
    }
    val panelEase = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    val panelShift = with(LocalDensity.current) { 48.dp.roundToPx() }
    AnimatedContent(
        panelMode, label = "panel", modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            (fadeIn(tween(220)) + slideInVertically(tween(340, easing = panelEase)) { panelShift }) togetherWith
                (fadeOut(tween(150)) + slideOutVertically(tween(220)) { panelShift })
        },
    ) { m ->
    when (m) {
        0 -> {}
        1 -> {
            val sf = selectedFiles()
            val oneArc = sf.singleOrNull()?.let { it.isFile && it.extension.lowercase() in Ops.archiveExts } == true
            SelectPanel(
                count = selected.size,
                onClose = { selected = emptySet() },
                onRename = { val p = selectedFiles(); if (p.isNotEmpty()) { selected = emptySet(); dialog = if (p.size == 1) Dlg.Rename(p[0]) else Dlg.BatchRename(p) } },
                onMore = { moreSheet = true },
                onAll = { selected = if (selected.size == readyItems.size) emptySet() else readyItems.map { it.file.path }.toSet() },
                actions = listOf(
                    BarAction("Kopyala", Ic.copy) { startClip(selectedFiles(), false) },
                    BarAction("Taşı", Ic.move) { startClip(selectedFiles(), true) },
                    BarAction("Paylaş", Ic.share) { shareFiles(ctx, selectedFiles())?.let(::say) },
                    BarAction(if (oneArc) "Çıkar" else "Sıkıştır", Ic.zip) { zipOrUnzip(selectedFiles()) },
                    BarAction("Sil", Ic.trash, danger = true) { askDelete(selectedFiles()) },
                ),
            )
        }
        2 -> PasteBar(
            text = "${c?.files?.size ?: 0} öğe ${if (c?.move == true) "taşınacak" else "kopyalanacak"}",
            confirm = if (c?.move == true) "Buraya taşı" else "Yapıştır",
            onCancel = { clip = null },
            onPaste = ::startPaste,
        )
        3 -> if (pick != null) {
            val chosen = selected.map(::File).filter { it.isFile }
            if (pick.multiple && chosen.isNotEmpty()) PasteBar("${chosen.size} dosya seçildi", "Seç", onCancel = { selected = emptySet() }) { onPicked(chosen) }
            else PasteBar(if (pick.multiple) "Dosyaları seç" else "Bir dosya seç", "Vazgeç", onCancel = onCancel, onPaste = onCancel)
        }
        4 -> if (save != null) PasteBar(
            text = "${save.count} öğe kaydedilecek", confirm = "Buraya kaydet", onCancel = onCancel,
        ) {
            val dest = dir
            runJob("Kaydediliyor") { prog ->
                val out = Receive.save(ctx.contentResolver, save, dest, prog)
                withContext(Dispatchers.Main) { onSaved(out.size) }
            }
        }
        else -> NavPanel(
            current = when {
                tab == Tab.FILES && favOpen -> NavItem.FAVS
                tab == Tab.FILES -> NavItem.FILES
                tab == Tab.SEARCH -> null
                tab == Tab.SETTINGS -> NavItem.SETTINGS
                else -> NavItem.HOME
            },
            onSelect = { n ->
                when (n) {
                    NavItem.HOME -> tab = Tab.HOME
                    NavItem.FILES -> { if (tab == Tab.FILES || favOpen) openDir(if (tab == Tab.FILES && !favOpen && category == null && tagOpen == null) volRoot else dir) else tab = Tab.FILES; origin = null }
                    NavItem.FAVS -> openFavs()
                    NavItem.SETTINGS -> tab = Tab.SETTINGS
                }
            },
            onPlus = {
                // Yeni öğe o an açık olan klasörde oluşturulur
                if (tab != Tab.FILES || category != null || favOpen || tagOpen != null) openDir(dir)
                createSheet = true
            },
            searching = tab == Tab.SEARCH, query = query, onQuery = { query = it },
            onSearch = { tab = Tab.SEARCH }, onSubmit = { prefs.addHistory(query) },
        )
    }
    }

    JobCard(Jobs.text, Jobs.progress)

    OptionSheet(sortSheet, "Sırala", Sort.entries.map { s ->
        SheetOption("${s.label} ${s.arrow(prefs.sort == s && prefs.sortRev)}", s.subFor(prefs.sort == s && prefs.sortRev), prefs.sort == s) {
            // Seçili ölçüte tekrar dokununca yön çevrilir
            if (prefs.sort == s) prefs.updateSortRev(!prefs.sortRev) else { prefs.updateSort(s); prefs.updateSortRev(false) }
            sortSheet = false
        }
    }) { sortSheet = false }

    val picked = if (moreSheet) selectedFiles() else emptyList()
    val oneArchive = picked.singleOrNull()?.let { it.isFile && it.extension.lowercase() in Ops.archiveExts } == true
    OptionSheet(moreSheet, if (picked.size == 1) picked[0].name else "${picked.size} öğe", listOf(
        SheetOption("Paylaş", "Başka bir uygulamaya gönder", false) { moreSheet = false; shareFiles(ctx, picked)?.let(::say) },
        SheetOption("Wi-Fi ile gönder", "Aynı ağdaki cihaz tarayıcıdan ya da QR ile indirir", false) { moreSheet = false; val fs = picked.filter { it.isFile }; if (fs.isEmpty()) say("Klasörler gönderilemez; içindeki dosyaları seç") else { selected = emptySet(); sendFiles = fs } },
        SheetOption(if (oneArchive) "Buraya çıkar" else "ZIP olarak sıkıştır", if (oneArchive) "Arşivin adıyla yeni bir klasöre" else "Bu klasörde yeni bir arşiv oluşturur", false) { moreSheet = false; zipOrUnzip(picked) },
        SheetOption("Yeniden adlandır", if (picked.size > 1) "Sırayla numaralanır: Ad 001, Ad 002 …" else "Yeni bir ad ver", false) {
            moreSheet = false; selected = emptySet()
            dialog = if (picked.size == 1) Dlg.Rename(picked[0]) else Dlg.BatchRename(picked)
        },
    )) { moreSheet = false }

    val zf = zipAsk.orEmpty()
    OptionSheet(zipAsk != null, if (zf.size == 1) zf[0].name else "${zf.size} öğe", listOf(
        SheetOption("ZIP", "Şifresiz arşiv", false) { zipAsk = null; makeZip(zf, null) },
        SheetOption("Şifreli ZIP", "AES-256 ile şifrelenir, açarken şifre sorulur", false) { zipAsk = null; dialog = Dlg.ZipPassword(zf) },
    ), onClose = { zipAsk = null })
    OptionSheet(createSheet, "Oluştur", listOfNotNull(
        clip?.let { cl -> SheetOption(if (cl.move) "Buraya taşı" else "Yapıştır", "${cl.files.size} öğe bu klasöre", false) { createSheet = false; startPaste() } },
        SheetOption("Yeni klasör", "Bu klasörün içinde", false) { createSheet = false; dialog = Dlg.NewFolder },
        SheetOption("Yeni metin dosyası", "Boş bir .txt dosyası oluşturup düzenleyicide açar", false) { createSheet = false; dialog = Dlg.NewText },
    )) { createSheet = false }

    val ca = clashAsk
    OptionSheet(ca != null, "Aynı adda öğe var", listOf(
        SheetOption("İkisini de tut", "Yeni gelen (2) ekiyle kaydedilir", false) { ca?.let { paste(it.first, it.second, Clash.KEEP_BOTH) } },
        SheetOption("Değiştir", "Hedefteki öğenin üzerine yazılır", false) { ca?.let { paste(it.first, it.second, Clash.REPLACE) } },
        SheetOption("Atla", "Çakışan öğeler olduğu yerde kalır", false) { ca?.let { paste(it.first, it.second, Clash.SKIP) } },
    )) { clashAsk = null }

    val nm = netMenu
    OptionSheet(nm != null, nm?.title ?: "", listOf(
        SheetOption("Düzenle", nm?.address ?: "", false) { netMenu = null; netForm = nm; netFormOpen = true },
        SheetOption("Kaldır", "Kayıtlı bağlantı silinir; sunucudaki dosyalara dokunulmaz", false) { netMenu = null; nm?.let { dialog = Dlg.RemoveNet(it) } },
    )) { netMenu = null }
    if (netFormOpen) NetFormDialog(netForm, onDismiss = { netFormOpen = false }) { prefs.saveNet(it); netFormOpen = false }

    val am = appMenu
    OptionSheet(am != null, am?.label ?: "", listOf(
        SheetOption("Aç", am?.pkg ?: "", false) {
            appMenu = null
            am?.let { a -> ctx.packageManager.getLaunchIntentForPackage(a.pkg)?.let { runCatching { ctx.startActivity(it) } } ?: say("Bu uygulama açılamıyor") }
        },
        SheetOption("APK'yı kaydet", if (am?.split == true) "Bölünmüş APK: yalnızca temel parça kaydedilir" else "İndirilenler/Raf klasörüne", false) {
            appMenu = null
            am?.let { a ->
                runJob("APK kaydediliyor") { prog ->
                    val out = Ops.copyFile(a.apk, File(internalRoot, "Download/Raf"), apkFileName(a.label, a.version), prog)
                    say("${out.name} İndirilenler/Raf klasörüne kaydedildi")
                }
            }
        },
        SheetOption("Uygulama bilgisi", "Sistem ayarlarında aç", false) {
            appMenu = null
            am?.let { a -> runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.pkg}"))) } }
        },
        SheetOption("Kaldır", "Android onay penceresi açılır", false) {
            appMenu = null
            am?.let { a -> runCatching { ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${a.pkg}"))) }.onFailure { say("Kaldırma penceresi açılamadı") } }
        },
    )) { appMenu = null }

    OptionSheet(tagsSheet, "Etiketler", prefs.tagList.map { t ->
        SheetOption(t.name, "${prefs.pathsWith(t.id).size} öğe · düzenle", false) { tagsSheet = false; dialog = Dlg.TagEdit(t.id, null) }
    } + SheetOption("+ Yeni etiket", "Ad ve renk seç", false) { tagsSheet = false; dialog = Dlg.TagEdit(null, null) }) { tagsSheet = false }

    val tm = trashMenu
    OptionSheet(tm != null, tm?.name ?: "", listOf(
        SheetOption("Geri yükle", "Eski konumuna döner", false) {
            trashMenu = null
            tm?.let { t -> runJob("Geri yükleniyor") { Trash.restoreItems(listOf(t)); say("${t.name} geri yüklendi") } }
        },
        SheetOption("Kalıcı olarak sil", "Bu işlem geri alınamaz", false) { trashMenu = null; tm?.let { dialog = Dlg.Purge(listOf(it)) } },
    )) { trashMenu = null }

    val d = detail
    DetailSheet(
        entry = d,
        typeLabel = d?.let { if (it.isDir) "Klasör" else "${it.ext} dosyası" } ?: "",
        facts = d?.let { e ->
            listOf(
                if (e.isDir) Fact("İçerik", "${e.childCount} öğe") else Fact("Boyut", sizeText(e.size)),
                Fact("Değiştirilme", dateText(e.modified)),
            ) + extraFacts + listOf(
                Fact("Konum", crumbs(e.file.parentFile ?: e.file, vols).joinToString(" › ") { it.label }) { detail = null; openDir(e.file.parentFile ?: e.file) },
                Fact("Tam yol", e.file.path),
            ) + if (e.isDir) emptyList() else listOf(
                sha?.takeIf { it.first == e.file.path }?.let { (_, h) ->
                    Fact("SHA-256", h.chunked(16).joinToString("\n")) { copyText(ctx, h); say("SHA-256 kopyalandı") }
                } ?: Fact("SHA-256", "Hesapla") {
                    val f = e.file
                    runJob("SHA-256 hesaplanıyor") { prog -> val h = Props.sha256(f, prog); sha = f.path to h }
                },
            )
        } ?: emptyList(),
        tagList = prefs.tagList,
        fav = d != null && d.file.path in prefs.favorites,
        tags = d?.let { prefs.tags[it.file.path] }.orEmpty(),
        onTag = { id -> d?.let { prefs.toggleTag(it.file.path, id) } },
        onFav = { d?.let { prefs.toggleFavorite(it.file.path) } },
        actions = DetailActions(
            open = { d?.let { e -> detail = null; if (e.isDir) openDir(e.file) else openAny(e.file) } },
            openWith = { d?.let { e -> openFile(ctx, e.file, chooser = true)?.let(::say) } },
            zip = { d?.let { zipOrUnzip(listOf(it.file)) } },
            share = { d?.let { shareFiles(ctx, listOf(it.file))?.let(::say) } },
            wifiSend = { d?.let { e -> if (e.isDir) say("Klasörler gönderilemez") else { detail = null; sendFiles = listOf(e.file) } } },
            shortcut = { d?.let { e -> detail = null; say(pinShortcut(ctx, e.file)) } },
            copy = { d?.let { e -> detail = null; startClip(listOf(e.file), false) } },
            move = { d?.let { e -> detail = null; startClip(listOf(e.file), true) } },
            copyPath = { d?.let { e -> copyText(ctx, e.file.path); say("Yol kopyalandı") } },
            rename = { d?.let { dialog = Dlg.Rename(it.file) } },
            delete = { d?.let { askDelete(listOf(it.file)) } },
        ),
        onClose = { detail = null },
    )

    when (val g = dialog) {
        is Dlg.Delete -> AppDialog(
            title = if (g.files.size == 1) "${g.files[0].name} silinsin mi?" else "${g.files.size} öğe silinsin mi?",
            body = if (g.files.any { Adb.restricted(it) }) "Android/data ve obb'deki öğeler kalıcı silinir, geri alınamaz." else "Çöp kutusuna taşınır, istersen geri alabilirsin.",
            confirm = "Sil", danger = true, onDismiss = { dialog = null },
        ) { dialog = null; deleteNow(g.files) }
        is Dlg.ZipPassword -> AppDialog(
            title = "Arşiv şifresi", body = "Şifreyi unutursan arşiv açılamaz, bir yere not et.",
            input = "", confirm = "Sıkıştır", secret = true, onDismiss = { dialog = null },
        ) { pw ->
            if (pw.length < 4) say("Şifre en az 4 karakter olmalı") else { dialog = null; makeZip(g.files, pw) }
        }
        is Dlg.BatchRename -> AppDialog(
            title = "${g.files.size} öğeyi yeniden adlandır", body = "Öğeler listedeki sırayla numaralanır: Ad 001, Ad 002 … Uzantılar korunur.",
            input = "", confirm = "Adlandır", onDismiss = { dialog = null },
        ) { name ->
            try {
                val out = Ops.batchRename(g.files, name)
                g.files.forEachIndexed { i, f -> prefs.moveFavorite(f.path, out[i].path); prefs.moveTags(f.path, out[i].path) }
                dialog = null; refresh++; say("${out.size} öğe yeniden adlandırıldı")
            } catch (e: Exception) { say(e.message ?: "Yeniden adlandırılamadı") }
        }
        is Dlg.ArcPassword -> AppDialog(
            title = if (g.wrong) "Şifre tutmadı" else "Arşiv şifreli", body = "${g.file.name} için şifreyi gir.",
            input = "", secret = true, confirm = "Aç", onDismiss = { dialog = null },
        ) { pw ->
            if (pw.isNotEmpty()) { arcPw = arcPw + (g.file.path to pw); dialog = null; g.retry?.invoke() }
        }
        is Dlg.Rename -> AppDialog(title = "Yeniden adlandır", input = g.file.name, confirm = "Kaydet", onDismiss = { dialog = null }) { name ->
            if (name.trim() == g.file.name) { dialog = null; return@AppDialog }
            if (Adb.restricted(g.file)) { dialog = null; detail = null; runJob("Yeniden adlandırılıyor") { AdbFs.rename(g.file, name.trim()) }; return@AppDialog }
            try { val nf = Ops.rename(g.file, name); prefs.moveFavorite(g.file.path, nf.path); prefs.moveTags(g.file.path, nf.path); dialog = null; detail = null; refresh++ } catch (e: Exception) { say(e.message ?: "Yeniden adlandırılamadı") }
        }
        Dlg.NewFolder -> AppDialog(title = "Yeni klasör", input = "", confirm = "Oluştur", onDismiss = { dialog = null }) { name ->
            if (Adb.restricted(dir)) { dialog = null; runJob("Klasör oluşturuluyor") { AdbFs.mkdir(File(dir, name.trim())) }; return@AppDialog }
            try { Ops.mkdir(dir, name); dialog = null; refresh++ } catch (e: Exception) { say(e.message ?: "Klasör oluşturulamadı") }
        }
        Dlg.NewText -> AppDialog(title = "Yeni metin dosyası", input = "Yeni not.txt", confirm = "Oluştur", onDismiss = { dialog = null }) { name ->
            try { val f = TextFiles.create(dir, name); dialog = null; refresh++; viewer = f; gallery = emptyList() } catch (e: Exception) { say(e.message ?: "Dosya oluşturulamadı") }
        }
        is Dlg.TagEdit -> {
            val t = g.id?.let { prefs.tag(it) }
            TagDialog(
                title = if (t == null) "Yeni etiket" else "Etiketi düzenle",
                name = t?.name ?: "", color = t?.color ?: (prefs.tagList.size % TagColors.size),
                onDismiss = { dialog = null },
                onDelete = t?.let { tt -> { dialog = Dlg.TagDelete(tt.id) } },
            ) { name, col ->
                if (t == null) { val id = prefs.addTag(name, col); g.assignTo?.let { prefs.toggleTag(it, id) } }
                else prefs.updateTag(t.id, name, col)
                dialog = null
            }
        }
        is Dlg.TagDelete -> AppDialog(
            title = "\"${prefs.tag(g.id)?.name ?: "Etiket"}\" silinsin mi?",
            body = "Etiket ${prefs.pathsWith(g.id).size} öğeden kaldırılır. Dosyaların kendisi silinmez.",
            confirm = "Sil", danger = true, onDismiss = { dialog = null },
        ) {
            if (tagOpen == g.id) { tagOpen = null; tab = Tab.HOME }
            prefs.deleteTag(g.id); dialog = null
        }
        is Dlg.DeleteEmpty -> AppDialog(
            title = "${g.dirs.size} boş klasör silinsin mi?", body = "Bu klasörlerde hiç dosya yok. Silinenler çöp kutusuna gitmez.",
            confirm = "Sil", danger = true, onDismiss = { dialog = null },
        ) {
            dialog = null
            runJob("Boş klasörler siliniyor") { val n = Clean.deleteEmpty(g.dirs); say("$n boş klasör silindi"); cleanRescan++ }
        }
        is Dlg.Purge -> AppDialog(
            title = "${g.items[0].name} kalıcı olarak silinsin mi?", body = "Bu işlem geri alınamaz.",
            confirm = "Kalıcı sil", danger = true, onDismiss = { dialog = null },
        ) { dialog = null; runJob("Siliniyor") { Trash.purge(g.items); say("Kalıcı olarak silindi") } }
        is Dlg.NetDelete -> AppDialog(
            title = if (g.entries.size == 1) "${g.entries[0].name} silinsin mi?" else "${g.entries.size} öğe silinsin mi?",
            body = "Sunucudan kalıcı olarak silinir. Ağda çöp kutusu yok, bu işlem geri alınamaz.",
            confirm = "Kalıcı sil", danger = true, onDismiss = { dialog = null },
        ) {
            dialog = null
            netJob("Siliniyor") { prog ->
                openFs(g.conn).use { fs -> g.entries.forEachIndexed { i, e -> fs.delete(joinPath(g.dir, e.name), e.isDir); prog((i + 1f) / g.entries.size) } }
                say(if (g.entries.size == 1) "${g.entries[0].name} silindi" else "${g.entries.size} öğe silindi")
            }
        }
        is Dlg.NetRename -> AppDialog(title = "Yeniden adlandır", input = g.entry.name, confirm = "Kaydet", onDismiss = { dialog = null }) { raw ->
            val name = raw.trim()
            when {
                name == g.entry.name -> dialog = null
                name.isEmpty() || name.contains('/') || name.contains('\\') -> say("Geçersiz ad")
                else -> {
                    dialog = null
                    netJob("Yeniden adlandırılıyor") {
                        openFs(g.conn).use { fs ->
                            if (fs.list(g.dir).any { it.name == name }) throw IOException("Bu adda bir öğe zaten var")
                            fs.rename(joinPath(g.dir, g.entry.name), joinPath(g.dir, name))
                        }
                    }
                }
            }
        }
        is Dlg.NetMkdir -> AppDialog(title = "Yeni klasör", input = "", confirm = "Oluştur", onDismiss = { dialog = null }) { raw ->
            val name = raw.trim()
            if (name.isEmpty() || name.contains('/') || name.contains('\\')) say("Geçersiz ad")
            else {
                dialog = null
                netJob("Klasör oluşturuluyor") {
                    openFs(g.conn).use { fs ->
                        if (fs.list(g.dir).any { it.name == name }) throw IOException("Bu adda bir öğe zaten var")
                        fs.mkdir(joinPath(g.dir, name))
                    }
                }
            }
        }
        is Dlg.RemoveNet -> AppDialog(
            title = "${g.conn.title} kaldırılsın mı?", body = "Kayıtlı bağlantı ve şifresi silinir. Sunucudaki dosyalara dokunulmaz.",
            confirm = "Kaldır", danger = true, onDismiss = { dialog = null },
        ) { dialog = null; prefs.removeNet(g.conn.id) }
        is Dlg.CleanDelete -> AppDialog(
            title = "Kalıcı olarak silinsin mi?",
            body = (if (g.files.isNotEmpty()) "${g.files.size} dosya (${sizeText(g.files.sumOf { it.length() })})" else "") +
                (if (g.trash) (if (g.files.isNotEmpty()) " ve çöp kutusu" else "Çöp kutusu") else "") + " silinir. Bu işlem geri alınamaz.",
            confirm = "Sil", danger = true, onDismiss = { dialog = null },
        ) {
            dialog = null; val all = if (g.trash) trashItems.orEmpty() else emptyList()
            runJob("Siliniyor") { prog ->
                var freed = 0L
                g.files.forEachIndexed { i, f -> val n = f.length(); if (f.delete()) freed += n; prog((i + 1f) / (g.files.size + 1)) }
                if (all.isNotEmpty()) { freed += cleanTrashSize; Trash.purge(all) }
                cleanSel = emptySet(); cleanRescan++
                say("${sizeText(freed)} yer açıldı")
            }
        }
        Dlg.EmptyTrash -> AppDialog(
            title = "Çöp kutusu boşaltılsın mı?", body = "${trashItems?.size ?: 0} öğe kalıcı olarak silinir. Bu işlem geri alınamaz.",
            confirm = "Boşalt", danger = true, onDismiss = { dialog = null },
        ) { dialog = null; val all = trashItems.orEmpty(); runJob("Boşaltılıyor") { Trash.purge(all); say("Çöp kutusu boşaltıldı") } }
        null -> {}
    }

    arcs.lastOrNull()?.let { a ->
        // Önbellekteki (ağdan ya da başka arşivden gelen) arşivler İndirilenler/Raf'a, diğerleri kendi klasörüne çıkar
        val destParent = if (a.path.startsWith(ctx.cacheDir.path)) File(internalRoot, "Download/Raf") else a.parentFile ?: File(internalRoot, "Download/Raf")
        key(a.path) { PopIn {
            ArchiveScreen(
                archive = a, password = arcPw[a.path], backEnabled = viewer == null && stream == null,
                onPassword = { wrong -> dialog = Dlg.ArcPassword(a, wrong, null) },
                onClose = { arcs = arcs.dropLast(1) },
                onOpen = { e ->
                    arcJob(a, "Açılıyor") { pw, prog ->
                        val out = File(ctx.cacheDir, "arsiv/${System.nanoTime()}")
                        Arc.extract(a, setOf(e.path), e.parent, out, pw, prog)
                        openAny(File(out, e.name))
                    }
                },
                onExtract = { paths, base ->
                    arcJob(a, "Çıkarılıyor") { pw, prog ->
                        val n = Arc.extract(a, paths, base, destParent, pw, prog)
                        say("$n öğe ${destParent.name} klasörüne çıkarıldı")
                    }
                },
                onExtractAll = { top ->
                    arcJob(a, "Çıkarılıyor") { pw, prog ->
                        destParent.mkdirs()
                        val dir = File(destParent, Ops.uniqueName(destParent, a.nameWithoutExtension))
                        try { Arc.extract(a, top, "", dir, pw, prog) } catch (e: Exception) { dir.deleteRecursively(); throw e }
                        say("${dir.name} klasörüne çıkarıldı")
                    }
                },
            )
        } }
    }

    stream?.let { s -> key(s.path) { PopIn {
        StreamScreen(s.name, s.size, s.video, onBack = { stream = null }, open = {
            val fs = openFs(s.conn)
            val r = try { fs.random(s.path) ?: throw IOException("Bu bağlantıda doğrudan oynatma yok") } catch (e: Exception) { runCatching { fs.close() }; throw e }
            object : RandomSource by r { override fun close() { r.close(); runCatching { fs.close() } } }
        })
    } } }

    // Önizleme: yumuşakça büyüyerek açılır, solarak kapanır
    var lastViewer by remember { mutableStateOf<File?>(null) }
    if (viewer != null) lastViewer = viewer
    AnimatedVisibility(
        viewer != null,
        enter = fadeIn(tween(240)) + scaleIn(tween(320, easing = panelEase), initialScale = 0.96f),
        exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.98f),
    ) {
        lastViewer?.let { f ->
            key(f.path) {
                ViewerScreen(
                    f, gallery, onBack = { viewer = null },
                    onShare = { x -> shareFiles(ctx, listOf(x))?.let { say(it) } },
                    onOpenWith = { x -> openFile(ctx, x, chooser = true)?.let { say(it) } },
                    onSaved = { refresh++ },
                )
            }
        }
    }

    DisposableEffect(Unit) {
        ApkInstaller.listener = { ok, msg ->
            apkBusy = false
            if (ok) { say("${apkInfo?.label ?: "Uygulama"} yüklendi"); apkFile = null; refresh++ }
            else say(if (msg.isNullOrBlank()) "Yükleme iptal edildi" else "Yüklenemedi: $msg")
        }
        onDispose { ApkInstaller.listener = null }
    }
    AdbSheet(
        adbSheet, adbBusy,
        onPair = {
            if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifAsk.launch(Manifest.permission.POST_NOTIFICATIONS); say("Kod bildirimden girilir; önce bildirim izni ver")
            } else { AdbPair.ask(ctx); openDevSettings(ctx) }
        },
        onConnect = {
            adbBusy = true
            scope.launch {
                val r = withContext(Dispatchers.IO) { Adb.connect(ctx) }
                adbBusy = false
                if (r.isSuccess) { adbSheet = false; refresh++; say("Bağlandı") }
            }
        },
        onDisconnect = { Adb.disconnect(); refresh++ },
        onDevSettings = { openDevSettings(ctx) },
        onClose = { adbSheet = false },
    )
    SendSheet(sendFiles, sendAddr, sendErr, sendCount, onCopy = { copyText(ctx, it); say("Adres kopyalandı") }, onClose = { sendFiles = null })
    ApkSheet(
        apkFile, apkInfo, apkBusy,
        onInstall = {
            val f = apkFile
            if (f != null) {
                if (!ApkInstaller.allowed(ctx)) {
                    say("Raf'a \"Bilinmeyen uygulamaları yükle\" izni ver, sonra tekrar dene")
                    runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))) }
                } else {
                    apkBusy = true
                    scope.launch {
                        val r = withContext(Dispatchers.IO) { runCatching { ApkInstaller.install(ctx, f) } }
                        r.onFailure { apkBusy = false; say("Yüklenemedi: ${it.message ?: "bilinmeyen hata"}") }
                    }
                }
            }
        },
        onOpenWith = { apkFile?.let { openFile(ctx, it)?.let(::say) }; apkFile = null },
        onClose = { if (!apkBusy) apkFile = null },
    )

    val u = update
    val sheet = when {
        updFailed -> UpdSheet.DownloadFailed
        u is UpdateState.Available && u.info.code != dismissedCode -> UpdSheet.Ready(u.info)
        u is UpdateState.Downloading && u.info.code == dismissedCode -> UpdSheet.Loading(u.info, u.percent)
        u is UpdateState.Installing && u.info.code == dismissedCode -> UpdSheet.Installing(u.info)
        updAsked && u == UpdateState.UpToDate -> UpdSheet.UpToDate
        updAsked && u == UpdateState.Failed -> UpdSheet.CheckFailed
        else -> null
    }
    UpdateSheet(
        sheet, BuildConfig.VERSION_NAME,
        onUpdate = { (u as? UpdateState.Available)?.let { dismissedCode = it.info.code }; Updater.install(ctx) },
        onLater = { (u as? UpdateState.Available)?.let { dismissedCode = it.info.code }; updFailed = false; updAsked = false },
        onRetry = { if (updFailed) { updFailed = false; Updater.install(ctx) } else Updater.check(force = true) },
    )
    // Bildirim en üstte: alt sayfaların ve perdenin önünde görünür
    Toast(toast) { toast?.undo?.invoke() }
}

private fun copyText(ctx: Context, text: String) {
    ctx.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Raf", text))
}

/** Klasörü ana ekrana kısayol olarak ekler; sonucu anlatan mesajı döndürür. */
private fun pinShortcut(ctx: Context, target: File): String {
    val sm = ctx.getSystemService(ShortcutManager::class.java)
    if (sm == null || !sm.isRequestPinShortcutSupported) return "Ana ekranın kısayol eklemeyi desteklemiyor"
    val intent = Intent(ctx, MainActivity::class.java).setAction(Incoming.ACTION_OPEN_DIR).putExtra(Incoming.EXTRA_DIR, target.path)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    val label = target.name.ifBlank { "Depolama" }
    val info = ShortcutInfo.Builder(ctx, "kisayol:" + target.path.hashCode())
        .setShortLabel(label.take(24)).setLongLabel(label)
        .setIcon(android.graphics.drawable.Icon.createWithAdaptiveBitmap(shortcutBitmap(target)))
        .setIntent(intent).build()
    return if (runCatching { sm.requestPinShortcut(info, null) }.getOrDefault(false)) "Ana ekrana ekleme penceresi açıldı" else "Kısayol eklenemedi"
}

/**
 * Kısayol ikonu (Claude Design · Ana ekran kısayolu): krem zeminde öğenin kendi simgesi,
 * sağ altta küçük kiremit Raf rozeti. Uyarlanabilir ikon: 108 birimlik kare, güvenli alan ortadaki 66.
 */
private fun shortcutBitmap(f: File): android.graphics.Bitmap {
    val px = 432
    val bmp = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    val u = px / 108f
    cv.drawColor(0xFFFFFDF8.toInt())
    val (d, col) = if (f.isDirectory) FileIc.folder(f.name) else FileIc.of(extOf(f.name))
    val path = androidx.core.graphics.PathParser.createPathFromPathData(d)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE; strokeWidth = 1.6f; strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND; color = col.toArgb()
    }
    val s = 40f * u / 24f
    cv.save(); cv.translate(54f * u - 12f * s, 52f * u - 12f * s); cv.scale(s, s); cv.drawPath(path, paint); cv.restore()
    // Raf rozeti: kiremit kare, içinde krem çekmece
    val bx = 62f * u; val by = 62f * u; val bs = 18f * u
    val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    fill.color = 0xFFFFFDF8.toInt(); cv.drawRoundRect(bx - 1.5f * u, by - 1.5f * u, bx + bs + 1.5f * u, by + bs + 1.5f * u, 6f * u, 6f * u, fill)
    fill.color = 0xFFA8492B.toInt(); cv.drawRoundRect(bx, by, bx + bs, by + bs, 5f * u, 5f * u, fill)
    fill.color = 0xFFFFFDF8.toInt(); cv.drawRoundRect(bx + 3.5f * u, by + 7.5f * u, bx + bs - 3.5f * u, by + bs - 4f * u, 2f * u, 2f * u, fill)
    fill.color = 0xFF1F1D1A.toInt(); cv.drawRoundRect(bx + 7.5f * u, by + 10.6f * u, bx + bs - 7.5f * u, by + 11.8f * u, 0.6f * u, 0.6f * u, fill)
    return bmp
}

/** Çöp kutusundaki öğelerin toplam boyutu. */
private fun trashSizeOf(items: List<Trash.Item>?): Long = items.orEmpty().sumOf { it.file.walkBottomUp().filter { f -> f.isFile }.sumOf { f -> f.length() } }

/** Ağdan doğrudan oynatılacak dosya. */
private data class StreamReq(val conn: NetConn, val path: String, val name: String, val size: Long, val video: Boolean)

/** Klasörün açıldığı yer: geri çıkınca dönülecek görünüm ve açılan klasörün yolu. */
private data class NavOrigin(val tab: Tab, val fav: Boolean, val category: Category?, val tag: Int?, val entry: String)

/** Kopyalanmak ya da taşınmak üzere bekleyen öğeler. */
private data class Clip(val files: List<File>, val move: Boolean)

private sealed class Dlg {
    data class Delete(val files: List<File>) : Dlg()
    data class Rename(val file: File) : Dlg()
    data object NewFolder : Dlg()
    data object NewText : Dlg()
    data class TagEdit(val id: Int?, val assignTo: String?) : Dlg()
    data class TagDelete(val id: Int) : Dlg()
    data class DeleteEmpty(val dirs: List<File>) : Dlg()
    data class BatchRename(val files: List<File>) : Dlg()
    data class ZipPassword(val files: List<File>) : Dlg()
    data class ArcPassword(val file: File, val wrong: Boolean, val retry: (() -> Unit)?) : Dlg()
    data class Purge(val items: List<Trash.Item>) : Dlg()
    data object EmptyTrash : Dlg()
    data class CleanDelete(val files: List<File>, val trash: Boolean) : Dlg()
    data class RemoveNet(val conn: NetConn) : Dlg()
    data class NetDelete(val conn: NetConn, val dir: String, val entries: List<RemoteEntry>) : Dlg()
    data class NetRename(val conn: NetConn, val dir: String, val entry: RemoteEntry) : Dlg()
    data class NetMkdir(val conn: NetConn, val dir: String) : Dlg()
}

private fun uriOf(ctx: Context, f: File): Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
private fun mimeOf(f: File): String = MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: "*/*"

/** Dosyayı uygun uygulamayla açar; açamazsa kullanıcıya gösterilecek mesajı döndürür. */
/** Geliştirici seçeneklerini açar (mümkünse kablosuz hata ayıklama satırı vurgulanır). */
private fun openDevSettings(ctx: Context) {
    val i = Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        .putExtra(":settings:fragment_args_key", "toggle_adb_wireless").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { ctx.startActivity(i) }.onFailure { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_DEVICE_INFO_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}

private fun openFile(ctx: Context, f: File, chooser: Boolean = false): String? = try {
    val i = Intent(Intent.ACTION_VIEW).setDataAndType(uriOf(ctx, f), mimeOf(f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    ctx.startActivity(if (chooser) Intent.createChooser(i, "Birlikte aç").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) else i)
    null
} catch (_: ActivityNotFoundException) {
    "Bu dosyayı açacak uygulama yok"
} catch (_: Exception) {
    "Dosya açılamadı"
}

/** Dosyaları paylaşır (klasörler paylaşılamaz). */
private fun shareFiles(ctx: Context, files: List<File>): String? {
    val only = files.filter { it.isFile }
    if (only.isEmpty()) return "Klasörler paylaşılamaz"
    return try {
        val uris = ArrayList(only.map { uriOf(ctx, it) })
        val mimes = only.map(::mimeOf).distinct()
        val i = if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
                else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        i.type = if (mimes.size == 1) mimes[0] else "*/*"
        i.clipData = ClipData.newRawUri(null, uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, "Paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        if (only.size < files.size) "Klasörler paylaşıma eklenmedi" else null
    } catch (_: Exception) {
        "Paylaşılamadı"
    }
}
