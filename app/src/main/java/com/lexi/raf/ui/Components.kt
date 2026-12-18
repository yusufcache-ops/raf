package com.lexi.raf.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.statusBarsPadding

/** Dokununca hafifçe küçülen tıklanabilir alan (tasarımdaki .tap). */
fun Modifier.tap(radius: Dp, onClick: () -> Unit): Modifier = this.then(Modifier.clip(RoundedCornerShape(radius))).then(
    Modifier.composedTap(onClick)
)

private fun Modifier.composedTap(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    this.scale(if (pressed) 0.96f else 1f).clickable(interactionSource = src, indication = null, onClick = onClick)
}

/** Yuvarlak cam düğme (geri, ara). */
@Composable
fun RoundButton(d: String, onClick: () -> Unit, tint: Color = C.text) {
    Box(Modifier.size(44.dp).glass(22.dp).tap(22.dp, onClick), contentAlignment = Alignment.Center) {
        Glyph(d, tint)
    }
}

/** Klasör ya da dosya uzantısı rozeti. */
@Composable
fun ItemBadge(isDir: Boolean, ext: String, size: Dp = 44.dp) {
    Box(Modifier.size(size).glass(14.dp), contentAlignment = Alignment.Center) {
        if (isDir) Glyph(Ic.folder, C.accent) else Text(ext, style = T.badge, maxLines = 1)
    }
}

/** Liste satırı: rozet, ad ve alt satır. */
@Composable
fun ItemRow(isDir: Boolean, ext: String, title: String, meta: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).tap(18.dp, onClick).padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ItemBadge(isDir, ext)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = T.bodyM, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, style = T.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Boş ya da hata durumu. */
@Composable
fun EmptyState(d: String, tint: Color, title: String, body: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().padding(top = 110.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(64.dp).glass(22.dp), contentAlignment = Alignment.Center) { Glyph(d, tint) }
        Text(title, style = T.bodyM.copy(fontSize = T.body.fontSize * 16 / 15))
        Text(body, style = T.small, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(10.dp))
            AccentButton(action, onAction, height = 48.dp)
        }
    }
}

@Composable
fun AccentButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 56.dp) {
    Box(
        modifier.height(height).clip(RoundedCornerShape(if (height > 50.dp) 20.dp else 16.dp)).background(C.accent)
            .tap(20.dp, onClick).padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = T.bodyM.copy(color = C.onAccent, fontWeight = FontWeight.SemiBold, fontSize = if (height > 50.dp) T.body.fontSize * 16 / 15 else T.body.fontSize)) }
}

/** Ekranın altından açılan seçenek listesi. */
data class SheetOption(val label: String, val sub: String, val on: Boolean, val pick: () -> Unit)

@Composable
fun OptionSheet(visible: Boolean, title: String, options: List<SheetOption>, onClose: () -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(C.scrim).clickable(remember { MutableInteractionSource() }, null, onClick = onClose))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(visible, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            Column(
                Modifier.fillMaxWidth()
                    .background(C.sheet, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).background(Color(0x47FFFFFF), RoundedCornerShape(2.dp)))
                Text(title, style = T.h2.copy(fontSize = T.h2.fontSize * 18 / 16), modifier = Modifier.padding(start = 12.dp, top = 4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    options.forEach { o ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 58.dp)
                                .background(if (o.on) C.accentSoft else Color.Transparent, RoundedCornerShape(16.dp))
                                .tap(16.dp, o.pick).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(o.label, style = T.bodyM)
                                Text(o.sub, style = T.small)
                            }
                            if (o.on) Glyph(Ic.check, C.accent, stroke = 2.2f)
                        }
                    }
                }
            }
        }
    }
}

/** Kısa bilgi kutusu (alt kısımda). */
@Composable
fun Toast(text: String?) {
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 100.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(text != null, enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut()) {
            Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).glass(18.dp, fill = C.toast).padding(horizontal = 18.dp, vertical = 14.dp), contentAlignment = Alignment.CenterStart) {
                Text(text ?: "", style = T.body.copy(fontSize = T.small.fontSize * 14 / 13))
            }
        }
    }
}

/** Başlık satırı: geri düğmesi ve başlık. */
@Composable
fun TopBar(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundButton(Ic.back, onBack)
        Text(title, style = T.h1s, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        trailing()
    }
}
