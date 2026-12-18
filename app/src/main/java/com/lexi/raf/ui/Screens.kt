package com.lexi.raf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.lexi.raf.sizeText
import com.lexi.raf.update.UpdateInfo

/** İzin ekranı (Claude Design · İzin ekranı). */
@Composable
fun PermissionScreen(onGrant: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(start = 28.dp, end = 28.dp, top = 84.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Box(Modifier.size(84.dp).glass(28.dp), contentAlignment = Alignment.Center) { Glyph(Ic.folder, C.accent, size = 36.dp) }
        Text("Dosyalarına erişim izni gerekiyor", style = T.h1.copy(lineHeight = T.h1.fontSize * 1.15f))
        Text("Klasörlerin ve dosyaların gösterilebilmesi için depolama erişimine izin vermen gerekir.", style = T.body.copy(color = C.muted, lineHeight = T.body.fontSize * 1.5f))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(
                "Dahili depolama, SD kart ve USB için geçerlidir",
                "Dosyaların cihazında kalır",
                "İzni istediğin zaman sistem ayarlarından kapatabilirsin",
            ).forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Glyph(Ic.check, C.accent)
                    Text(it, style = T.body.copy(fontSize = T.small.fontSize * 14 / 13))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        AccentButton("Erişime izin ver", onGrant, Modifier.fillMaxWidth())
        Text(
            "Açılan sayfada Raf için \"Tüm dosyalara erişime izin ver\"i aç, sonra geri dön.",
            style = T.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Arama: sonraki adımda gelecek. */
@Composable
fun SearchScreen() {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Arama", style = T.h1)
        Row(Modifier.fillMaxWidth().height(52.dp).glass(18.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Glyph(Ic.search, C.muted)
            Text("Dosya adı ara", style = T.body.copy(color = C.muted, fontSize = T.body.fontSize * 16 / 15))
        }
        EmptyState(Ic.search, C.accent, "Arama yakında", "Dosya araması bir sonraki sürümlerde gelecek.")
    }
}

enum class Tab(val label: String, val d: String) {
    HOME("Ana sayfa", Ic.home), FILES("Dosyalar", Ic.folder), SEARCH("Arama", Ic.search), SETTINGS("Ayarlar", Ic.settings)
}

/** Yüzen alt gezinme çubuğu. */
@Composable
fun NavBar(current: Tab, onSelect: (Tab) -> Unit) {
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(20.dp), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.fillMaxWidth().height(68.dp).glass(26.dp, fill = C.bar)
                .clickable(remember { MutableInteractionSource() }, null) {}.padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Tab.entries.forEach { t ->
                val on = t == current
                Column(
                    Modifier.weight(1f).fillMaxHeight().background(if (on) C.accentSoft else Color.Transparent, RoundedCornerShape(20.dp))
                        .tap(20.dp) { onSelect(t) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                ) {
                    Glyph(t.d, if (on) C.accent else C.muted)
                    Text(t.label, style = T.tiny.copy(color = if (on) C.accent else C.muted, fontWeight = FontWeight.Medium))
                }
            }
        }
    }
}

/** "Yenilikler" penceresi. */
@Composable
fun UpdateDialog(info: UpdateInfo, onUpdate: () -> Unit, onLater: () -> Unit) {
    Dialog(onDismissRequest = onLater) {
        Column(
            Modifier.fillMaxWidth().glass(28.dp, fill = C.dialog, line = Color(0x24FFFFFF)).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Yeni sürüm: ${info.name}", style = T.h2.copy(fontSize = T.h2.fontSize * 19 / 16))
            Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Yenilikler", style = T.section)
                Text(info.notes.ifBlank { "Ayrıntı yok." }, style = T.body.copy(fontSize = T.small.fontSize * 14 / 13, color = C.soft, lineHeight = T.body.fontSize * 1.45f))
                if (info.size > 0) Text("Boyut: ${sizeText(info.size)}", style = T.small)
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(50.dp).glass(16.dp).tap(16.dp, onLater), contentAlignment = Alignment.Center) {
                    Text("Sonra", style = T.bodyM)
                }
                Box(Modifier.weight(1f).height(50.dp).background(C.accent, RoundedCornerShape(16.dp)).tap(16.dp, onUpdate), contentAlignment = Alignment.Center) {
                    Text("Güncelle", style = T.bodyM.copy(color = C.onAccent, fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}
