package com.lexi.raf

import android.content.ActivityNotFoundException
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
import com.lexi.raf.ui.NavBar
import com.lexi.raf.ui.OptionSheet
import com.lexi.raf.ui.PermissionScreen
import com.lexi.raf.ui.RafTheme
import com.lexi.raf.ui.SearchScreen
import com.lexi.raf.ui.SettingsScreen
import com.lexi.raf.ui.SheetOption
import com.lexi.raf.ui.Tab
import com.lexi.raf.ui.Toast
import com.lexi.raf.ui.UpdateDialog
import com.lexi.raf.update.UpdateState
import com.lexi.raf.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    private var hasAccess by mutableStateOf(false)
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        val prefs = Prefs(this)
        setContent {
            RafTheme {
                Backdrop {
                    if (hasAccess) App(prefs, resumeTick, ::openAccessSettings) else PermissionScreen(onGrant = ::openAccessSettings)
                }
            }
        }
    }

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

@Composable
private fun App(prefs: Prefs, resumeTick: Int, onAllow: () -> Unit) {
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var dirPath by rememberSaveable { mutableStateOf<String?>(null) }
    var vols by remember { mutableStateOf<List<Volume>>(emptyList()) }
    var stats by remember { mutableStateOf<MediaStats?>(null) }
    var dirState by remember { mutableStateOf<DirState>(DirState.Loading) }
    var toast by remember { mutableStateOf<String?>(null) }
    var sortSheet by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf(Updater.state) }
    var dismissedCode by rememberSaveable { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        val l: (UpdateState) -> Unit = { update = it }
        Updater.listeners += l
        onDispose { Updater.listeners -= l }
    }
    LaunchedEffect(resumeTick) {
        vols = withContext(Dispatchers.IO) { volumes(ctx) }
        stats = withContext(Dispatchers.IO) { mediaStats(ctx) }
    }
    LaunchedEffect(toast) { if (toast != null) { delay(2500); toast = null } }

    val internalRoot = vols.firstOrNull()?.root ?: Environment.getExternalStorageDirectory()
    val dir = dirPath?.let(::File) ?: internalRoot
    val volRoot = vols.firstOrNull { dir.path == it.root.path || dir.path.startsWith(it.root.path + "/") }?.root ?: internalRoot

    LaunchedEffect(dir.path, prefs.showHidden, prefs.sort, resumeTick, tab) {
        if (tab != Tab.FILES) return@LaunchedEffect
        if (dirState !is DirState.Ready) dirState = DirState.Loading
        val items = withContext(Dispatchers.IO) { listDir(dir, prefs.showHidden, prefs.sort) }
        dirState = if (items == null) DirState.Denied else DirState.Ready(items)
    }

    fun openDir(f: File) { dirState = DirState.Loading; dirPath = f.path; tab = Tab.FILES }
    fun goBack() {
        when {
            sortSheet -> sortSheet = false
            tab == Tab.FILES && dir.path != volRoot.path && dir.parentFile != null -> openDir(dir.parentFile!!)
            else -> tab = Tab.HOME
        }
    }
    BackHandler(enabled = tab != Tab.HOME || sortSheet) { goBack() }

    Crossfade(tab, label = "sekme") { t ->
        when (t) {
            Tab.HOME -> HomeScreen(
                vols = vols, stats = stats,
                onSearch = { tab = Tab.SEARCH },
                onVolume = { openDir(it.root) },
                onCategory = { c ->
                    val f = File(internalRoot, c.folder)
                    when {
                        c == Category.ARCHIVES -> toast = "Arşiv listesi yakında geliyor"
                        f.isDirectory -> openDir(f)
                        else -> toast = "${c.label} klasörü bulunamadı"
                    }
                },
                onFile = { openFile(ctx, it)?.let { msg -> toast = msg } },
            )
            Tab.FILES -> BrowserScreen(
                title = if (dir.path == volRoot.path) vols.firstOrNull { it.root.path == dir.path }?.name ?: dir.name else dir.name,
                crumbs = crumbs(dir, vols),
                state = dirState,
                sort = prefs.sort,
                grid = prefs.grid,
                onBack = ::goBack,
                onCrumb = { openDir(it.dir) },
                onSort = { sortSheet = true },
                onToggleView = { prefs.updateGrid(!prefs.grid) },
                onOpen = { e -> if (e.isDir) openDir(e.file) else openFile(ctx, e.file)?.let { msg -> toast = msg } },
                onAllow = onAllow,
            )
            Tab.SEARCH -> SearchScreen()
            Tab.SETTINGS -> SettingsScreen(prefs, update, onSort = { sortSheet = true }, onInstall = { Updater.install(ctx) })
        }
    }

    NavBar(tab) { t -> if (t == Tab.FILES && tab == Tab.FILES) openDir(volRoot) else tab = t }

    OptionSheet(sortSheet, "Sırala", Sort.entries.map { s ->
        SheetOption(s.label, s.sub, prefs.sort == s) { prefs.updateSort(s); sortSheet = false }
    }) { sortSheet = false }

    Toast(toast)

    val u = update
    if (u is UpdateState.Available && u.info.code != dismissedCode) {
        UpdateDialog(u.info, onUpdate = { dismissedCode = u.info.code; Updater.install(ctx) }, onLater = { dismissedCode = u.info.code })
    }
}

/** Dosyayı uygun uygulamayla açar; açamazsa kullanıcıya gösterilecek mesajı döndürür. */
private fun openFile(ctx: Context, f: File): String? {
    val ext = f.name.substringAfterLast('.', "").lowercase()
    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    return try {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        null
    } catch (_: ActivityNotFoundException) {
        "Bu dosyayı açacak uygulama yok"
    } catch (_: Exception) {
        "Dosya açılamadı"
    }
}
