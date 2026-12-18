package com.lexi.raf.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexi.raf.data.WebShare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.concurrent.thread

/**
 * Wi-Fi ile paylaşım ekranı: açıkken telefon küçük bir web sunucusu olur, bilgisayarın tarayıcısından
 * dosya indirilip yüklenir. Ekrandan çıkınca sunucu kapanır.
 */
@Composable
fun ShareScreen(root: File, onBack: () -> Unit, onUploaded: () -> Unit) {
    var address by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var uploads by remember { mutableIntStateOf(0) }
    val holder = remember { arrayOfNulls<WebShare>(1) }
    val view = LocalView.current

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            val s = holder[0]; holder[0] = null
            if (s != null) thread { s.close() }
        }
    }
    LaunchedEffect(Unit) {
        val r = withContext(Dispatchers.IO) {
            runCatching {
                val ip = WebShare.localIp() ?: return@runCatching null
                val s = runCatching { WebShare(root, WebShare.newToken(), 8080) }.getOrElse { WebShare(root, WebShare.newToken(), 0) }
                holder[0] = s
                "http://$ip:${s.port}/${s.token}"
            }
        }
        r.onSuccess { if (it == null) error = "Wi-Fi'a bağlı değilsin. Telefonu bilgisayarla aynı ağa bağla ya da hotspot aç, sonra bu ekranı yeniden aç." else address = it }
            .onFailure { error = "Paylaşım başlatılamadı: ${it.message ?: "bilinmeyen hata"}" }
        // Yüklenen dosyalar için sayaç
        while (true) {
            delay(1000)
            val n = holder[0]?.uploads ?: 0
            if (n != uploads) { uploads = n; onUploaded() }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Wi-Fi ile paylaş", onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val err = error
            val addr = address
            when {
                err != null -> EmptyState(Ic.warn, C.danger, "Paylaşım açılamadı", err)
                addr == null -> Text("Başlatılıyor…", style = T.small, modifier = Modifier.padding(8.dp))
                else -> {
                    Column(Modifier.fillMaxWidth().glass(26.dp).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Bilgisayarın tarayıcısına bu adresi yaz", style = T.small)
                        Text(addr, style = T.h1s.copy(fontSize = 21.sp, color = C.accent, lineHeight = 30.sp))
                        Text(if (uploads > 0) "Paylaşım açık · $uploads dosya yüklendi" else "Paylaşım açık", style = T.small.copy(color = C.soft, fontWeight = T.bodyM.fontWeight))
                    }
                    Column(Modifier.fillMaxWidth().glass(22.dp).padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(
                            "Telefon ve bilgisayar aynı Wi-Fi ağında olmalı.",
                            "Tarayıcıdan dahili depolamada gezinebilir, dosya indirebilir ve klasörlere dosya yükleyebilirsin. Silme yok.",
                            "Adresin sonundaki kod gizli anahtardır: bilmeyen kimse dosyalarını göremez. Her açılışta değişir.",
                            "Paylaşım yalnızca bu ekran açıkken çalışır; geri çıkınca kapanır.",
                        ).forEach {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Glyph(Ic.check, C.accent)
                                Text(it, style = T.body.copy(fontSize = T.small.fontSize * 14 / 13, lineHeight = 20.sp))
                            }
                        }
                    }
                }
            }
        }
    }
}
