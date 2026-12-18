package com.lexi.raf.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.lexi.raf.data.AppInfo
import com.lexi.raf.sizeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Uygulama yöneticisi: yüklü uygulamalar; dokununca seçenekler açılır. */
@Composable
fun AppsScreen(apps: List<AppInfo>?, onBack: () -> Unit, onApp: (AppInfo) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Uygulamalar", onBack)
        Text(
            when {
                apps == null -> "Yükleniyor…"
                else -> "${apps.size} uygulama · ${sizeText(apps.sumOf { it.size })}"
            },
            style = T.small, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp),
        )
        if (apps != null && apps.isEmpty()) EmptyState(Ic.grid, C.accent, "Uygulama bulunamadı", "Yüklediğin uygulamalar burada görünür.")
        else if (apps != null) LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 180.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(apps, key = { it.pkg }) { a ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 60.dp).tap(18.dp) { onApp(a) }.padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AppIcon(a.pkg)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(a.label, style = T.bodyM, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOf(a.version, sizeText(a.size)).filter { it.isNotBlank() }.joinToString(" · "), style = T.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Glyph(Ic.more, C.muted, stroke = 2.6f) }
                }
            }
        }
    }
}

@Composable
private fun AppIcon(pkg: String) {
    val ctx = LocalContext.current
    var bmp by remember(pkg) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(pkg) {
        bmp = withContext(Dispatchers.IO) { runCatching { ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull() }
    }
    Box(Modifier.size(44.dp).glass(14.dp), contentAlignment = Alignment.Center) {
        bmp?.let { Image(it, contentDescription = null, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp))) }
    }
}
