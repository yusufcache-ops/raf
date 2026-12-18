package com.lexi.raf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lexi.raf.BuildConfig
import com.lexi.raf.data.Prefs
import com.lexi.raf.update.UpdateState
import com.lexi.raf.update.Updater

@Composable
fun SettingsScreen(prefs: Prefs, update: UpdateState, trashCount: Int, onSort: () -> Unit, onInstall: () -> Unit, onCheck: () -> Unit, onTrash: () -> Unit, onApps: () -> Unit, onNet: () -> Unit, onTags: () -> Unit, onSamples: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Ayarlar", style = T.h1)

        SectionTitle("Görünüm")
        Group {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Tema", style = T.bodyM, modifier = Modifier.weight(1f))
                Row(Modifier.background(C.fill, RoundedCornerShape(16.dp)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Segment("Açık", prefs.theme == 1) { prefs.updateTheme(1) }
                    Segment("Koyu", prefs.theme == 2) { prefs.updateTheme(2) }
                    Segment("Sistem", prefs.theme == 0) { prefs.updateTheme(0) }
                }
            }
            Divider()
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Varsayılan görünüm", style = T.bodyM, modifier = Modifier.weight(1f))
                Row(Modifier.background(C.fill, RoundedCornerShape(16.dp)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Segment("Liste", !prefs.grid) { prefs.updateGrid(false) }
                    Segment("Izgara", prefs.grid) { prefs.updateGrid(true) }
                }
            }
            Divider()
            NavRow("Sıralama", "${prefs.sort.label} ${prefs.sort.arrow(prefs.sortRev)}", onSort)
            Divider()
            Switch("Animasyonlar", "Geçişler ve dokunma efektleri", prefs.anim) { prefs.updateAnim(!prefs.anim) }
        }

        SectionTitle("Dosyalar")
        Group {
            Switch("Gizli dosyaları göster", "Adı nokta ile başlayan öğeler", prefs.showHidden) { prefs.updateHidden(!prefs.showHidden) }
            Divider()
            Switch("Silmeden önce sor", "Çöp kutusuna taşımadan önce onay ister", prefs.askDelete) { prefs.updateAskDelete(!prefs.askDelete) }
            Divider()
            NavRow("Çöp kutusu", if (trashCount == 0) "Boş" else "$trashCount öğe", onTrash)
            Divider()
            NavRow("Etiket adları", prefs.tagNames.joinToString(", "), onTags)
            Divider()
            NavRow("Uygulamalar", "Yüklü uygulamalar ve APK'lar", onApps)
            Divider()
            NavRow("Ağ ve paylaşım", if (prefs.nets.isEmpty()) "Wi-Fi paylaşımı, SMB, FTP" else "${prefs.nets.size} konum", onNet)
            Divider()
            NavRow("Deneme dosyaları oluştur", "Raf Deneme", onSamples)
        }

        SectionTitle("Uygulama")
        Group {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Sürüm ${BuildConfig.VERSION_NAME}", style = T.bodyM)
                    Text(
                        when (update) {
                            UpdateState.Checking -> "Denetleniyor…"
                            UpdateState.UpToDate -> "Güncel"
                            UpdateState.Failed -> "Denetlenemedi"
                            is UpdateState.Available -> "Yeni sürüm: ${update.info.name}"
                            is UpdateState.Downloading -> "İndiriliyor: %${update.percent}"
                            is UpdateState.Installing -> "Kuruluyor…"
                            UpdateState.Idle -> "Güncellemeleri denetle"
                        },
                        style = T.small.copy(color = if (update is UpdateState.Available) C.accent else C.muted),
                    )
                }
                when (update) {
                    is UpdateState.Available -> AccentButton("Güncelle", onInstall, height = 44.dp)
                    is UpdateState.Downloading, is UpdateState.Installing -> {}
                    else -> Box(Modifier.height(44.dp).glass(22.dp).tap(22.dp, onCheck).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                        Text("Denetle", style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13))
                    }
                }
            }
            if (update is UpdateState.Downloading) {
                Box(Modifier.padding(bottom = 16.dp)) { Bar(listOf(update.percent / 100f to C.accent), 4) }
            }
        }
    }
}

@Composable
private fun SectionTitle(t: String) = Text(t, style = T.section, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 0.dp).offset(y = 6.dp))

@Composable
private fun Group(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().glass(22.dp).padding(horizontal = 16.dp, vertical = 2.dp)) { content() }
}

@Composable
private fun Divider() = Box(Modifier.fillMaxWidth().height(1.dp).background(C.divider))

@Composable
private fun Segment(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(44.dp).background(if (on) C.ink else Color.Transparent, RoundedCornerShape(13.dp)).tap(13.dp, onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13, color = if (on) C.onInk else C.text)) }
}

@Composable
private fun NavRow(label: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).tap(0.dp, onClick), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = T.bodyM, modifier = Modifier.weight(1f))
        Text(value, style = T.small.copy(fontSize = T.small.fontSize * 14 / 13))
        Glyph(Ic.chevron, C.muted, size = 18.dp, modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
fun Switch(label: String, sub: String, on: Boolean, onClick: () -> Unit) {
    val knob by animateDpAsState(if (on) 20.dp else 0.dp, label = "knob")
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).tap(0.dp, onClick), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = T.bodyM)
            Text(sub, style = T.small)
        }
        Box(Modifier.width(52.dp).height(32.dp).background(if (on) C.accent else C.fillDark, RoundedCornerShape(16.dp)).padding(4.dp)) {
            Box(Modifier.offset(x = knob).size(24.dp).background(C.knob, RoundedCornerShape(12.dp)))
        }
    }
}
