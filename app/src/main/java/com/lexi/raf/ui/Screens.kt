package com.lexi.raf.ui

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lexi.raf.BuildConfig
import com.lexi.raf.sizeText
import com.lexi.raf.update.UpdateState
import com.lexi.raf.update.Updater

/** İzin verilene kadar gösterilen ekran. */
@Composable
fun PermissionScreen(onGrant: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().padding(32.dp).fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Raf", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(16.dp))
            Text("Dosyalarını yönetebilmem için tüm dosyalara erişim izni gerekiyor.",
                style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Açılan sayfada Raf için \"Tüm dosyalara erişime izin ver\"i aç, sonra geri dön.",
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            Button(onClick = onGrant) { Text("İzin ver") }
        }
    }
}

/** Geçici ana sayfa: depolama özeti ve güncelleme. Dosya gezgini sonraki adımda gelecek. */
@Composable
fun HomeScreen() {
    val update = rememberUpdateState()
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Raf", style = MaterialTheme.typography.headlineLarge)
            StorageCard()
            Card(Modifier.fillMaxWidth()) {
                Text("Dosya gezgini bir sonraki sürümde geliyor.", Modifier.padding(20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            UpdateCard(update)
        }
    }
    UpdateDialog(update)
}

@Composable
private fun StorageCard() {
    val (used, total) = remember {
        val st = StatFs(Environment.getExternalStorageDirectory().path)
        (st.totalBytes - st.availableBytes) to st.totalBytes
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Dahili depolama", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(progress = { if (total > 0) used.toFloat() / total else 0f }, Modifier.fillMaxWidth())
            Text("${sizeText(used)} / ${sizeText(total)} kullanılıyor",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun rememberUpdateState(): UpdateState {
    var s by remember { mutableStateOf(Updater.state) }
    DisposableEffect(Unit) {
        val l: (UpdateState) -> Unit = { s = it }
        Updater.listeners += l
        onDispose { Updater.listeners -= l }
    }
    return s
}

@Composable
private fun UpdateCard(s: UpdateState) {
    val ctx = LocalContext.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sürüm ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
            when (s) {
                is UpdateState.Downloading -> {
                    Text("İndiriliyor: %${s.percent}")
                    LinearProgressIndicator(progress = { s.percent / 100f }, Modifier.fillMaxWidth())
                }
                is UpdateState.Installing -> Text("Kuruluyor…")
                is UpdateState.Available -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Yeni sürüm: ${s.info.name}", Modifier.weight(1f))
                    Button(onClick = { Updater.install(ctx) }) { Text("Güncelle") }
                }
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(when (s) {
                        UpdateState.Checking -> "Denetleniyor…"
                        UpdateState.UpToDate -> "Güncel"
                        UpdateState.Failed -> "Denetlenemedi"
                        else -> ""
                    }, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { Updater.check(force = true) }, enabled = s != UpdateState.Checking) {
                        Text("Denetle")
                    }
                }
            }
        }
    }
}

/** Yeni sürüm bulununca bir kez "Yenilikler" penceresi açılır. */
@Composable
private fun UpdateDialog(s: UpdateState) {
    val ctx = LocalContext.current
    var dismissedCode by rememberSaveable { mutableStateOf(0) }
    if (s !is UpdateState.Available || s.info.code == dismissedCode) return
    AlertDialog(
        onDismissRequest = { dismissedCode = s.info.code },
        title = { Text("Yeni sürüm: ${s.info.name}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Yenilikler", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Text(s.info.notes.ifBlank { "Ayrıntı yok." })
                if (s.info.size > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text("Boyut: ${sizeText(s.info.size)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { Button(onClick = { dismissedCode = s.info.code; Updater.install(ctx) }) { Text("Güncelle") } },
        dismissButton = { TextButton(onClick = { dismissedCode = s.info.code }) { Text("Sonra") } },
    )
}
