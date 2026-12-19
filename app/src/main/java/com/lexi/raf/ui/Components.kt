package com.lexi.raf.ui

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.window.Dialog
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
    val sc by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.96f else 1f, androidx.compose.animation.core.tween(200, easing = RafEase), label = "dokun")
    val al by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.85f else 1f, androidx.compose.animation.core.tween(200, easing = RafEase), label = "dokunA")
    this.graphicsLayer { scaleX = sc; scaleY = sc; alpha = al }.clickable(interactionSource = src, indication = null, onClick = onClick)
}

/** Yuvarlak cam düğme (geri, ara). */
@Composable
fun RoundButton(d: String, onClick: () -> Unit, tint: Color = C.text, fill: Boolean = false) {
    Box(Modifier.size(44.dp).glass(22.dp).tap(22.dp, onClick), contentAlignment = Alignment.Center) {
        Glyph(d, tint, fill = fill)
    }
}

/** Klasör ya da dosya uzantısı rozeti. */
@Composable
fun ItemBadge(isDir: Boolean, ext: String, size: Dp = 44.dp, name: String = "", file: java.io.File? = null) {
    val shape = RoundedCornerShape(if (size > 44.dp) 16.dp else 14.dp)
    val art: @Composable () -> Unit = { FileArt(isDir, ext, name, size) }
    if (!isDir && file != null && Thumbs.wants(file)) {
        // Resim/video önizlemesi ve APK ikonu; yüklenene kadar renkli kâğıt
        Box(Modifier.size(size).clip(shape), contentAlignment = Alignment.Center) { FileThumb(file, size, art) }
    } else Box(Modifier.size(size), contentAlignment = Alignment.Center) { art() }
}

/** Basılı tutmayı da destekleyen dokunma alanı. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tapLong(radius: Dp, onLong: (() -> Unit)?, onClick: () -> Unit): Modifier = this.clip(RoundedCornerShape(radius)).then(
    composed {
        val src = remember { MutableInteractionSource() }
        val pressed by src.collectIsPressedAsState()
        val sc by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.97f else 1f, androidx.compose.animation.core.tween(200, easing = RafEase), label = "uzun")
        this.graphicsLayer { scaleX = sc; scaleY = sc }.combinedClickable(interactionSource = src, indication = null, onLongClick = onLong, onClick = onClick)
    }
)

/** Seçim dairesi. */
@Composable
fun CheckDot(on: Boolean) {
    val fill by androidx.compose.animation.animateColorAsState(if (on) C.accent else Color.Transparent, androidx.compose.animation.core.tween(200, easing = RafEase), label = "onay")
    val line by androidx.compose.animation.animateColorAsState(if (on) C.accent else C.checkOff, androidx.compose.animation.core.tween(200, easing = RafEase), label = "onayK")
    val sc by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0.4f, androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 700f), label = "onayS")
    Box(
        Modifier.size(24.dp).background(fill, RoundedCornerShape(12.dp)).border(2.dp, line, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) { if (on) Glyph(Ic.check, C.onAccent, size = 16.dp, stroke = 2.6f, modifier = Modifier.graphicsLayer { scaleX = sc; scaleY = sc }) }
}

/** Liste satırı: rozet, ad ve alt satır; seçim modunda daire, değilse "⋮" düğmesi. */
@Composable
fun ItemRow(
    isDir: Boolean, ext: String, title: String, meta: String,
    selecting: Boolean = false, selected: Boolean = false,
    onLong: (() -> Unit)? = null, onMore: (() -> Unit)? = null, dots: List<Color> = emptyList(), file: java.io.File? = null, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().background(rowBg(selected), RoundedCornerShape(18.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).heightIn(min = 60.dp).tapLong(18.dp, onLong, onClick).padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ItemBadge(isDir, ext, name = title, file = file)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(title, style = T.bodyM, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    dots.forEach { Box(Modifier.size(8.dp).background(it, RoundedCornerShape(4.dp))) }
                }
                Text(meta, style = T.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (selecting) CheckDot(selected)
        }
        if (!selecting && onMore != null) {
            Box(Modifier.size(44.dp).tap(22.dp, onMore), contentAlignment = Alignment.Center) { Glyph(Ic.more, C.muted, stroke = 2.6f) }
        }
    }
}

@Composable
private fun rowBg(selected: Boolean): Color {
    val c by androidx.compose.animation.animateColorAsState(if (selected) C.accentSoft else Color.Transparent, androidx.compose.animation.core.tween(220, easing = RafEase), label = "satir")
    return c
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
        modifier.height(height).clip(RoundedCornerShape(if (height > 50.dp) 20.dp else 16.dp)).background(C.ink)
            .tap(20.dp, onClick).padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = T.bodyM.copy(color = C.onInk, fontWeight = FontWeight.SemiBold, fontSize = if (height > 50.dp) T.body.fontSize * 16 / 15 else T.body.fontSize)) }
}

/** Ekranın altından açılan seçenek listesi. */
data class SheetOption(val label: String, val sub: String, val on: Boolean, val pick: () -> Unit)

@Composable
fun OptionSheet(visible: Boolean, title: String, options: List<SheetOption>, onClose: () -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(androidx.compose.animation.core.tween(300)), exit = fadeOut(androidx.compose.animation.core.tween(220))) {
        Box(Modifier.fillMaxSize().background(C.scrim).clickable(remember { MutableInteractionSource() }, null, onClick = onClose))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(visible, enter = slideInVertically(androidx.compose.animation.core.tween(360, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f))) { it }, exit = slideOutVertically(androidx.compose.animation.core.tween(220, easing = androidx.compose.animation.core.FastOutLinearInEasing)) { it }) {
            Column(
                Modifier.fillMaxWidth()
                    .frost(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), tint = C.sheet, fallback = C.sheet, line = null)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).background(C.fillDark, RoundedCornerShape(2.dp)))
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

/** Kısa bilgi kutusu (alt kısımda), isteğe bağlı "Geri al" düğmesiyle. */
data class ToastMsg(val text: String, val undo: (() -> Unit)? = null, val id: Long = System.nanoTime())

@Composable
fun Toast(msg: ToastMsg?, onUndo: () -> Unit) {
    var last by remember { mutableStateOf(msg) }
    if (msg != null) last = msg
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 146.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(msg != null, enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut()) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).warmShadow(12.dp, RoundedCornerShape(18.dp), 0.12f).frost(18.dp, tint = C.toast, fallback = C.toast).padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(last?.text ?: "", style = T.body.copy(fontSize = T.small.fontSize * 14 / 13), modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                if (last?.undo != null) {
                    Box(Modifier.heightIn(min = 44.dp).tap(14.dp, onUndo).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text("Geri al", style = T.bodyM.copy(color = C.accent, fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        }
    }
}

/** Süren işlemin ilerleme kartı. */
@Composable
fun JobCard(text: String?, progress: Float) {
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 146.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(text != null, enter = fadeIn(), exit = fadeOut()) {
            Column(Modifier.fillMaxWidth().warmShadow(12.dp, RoundedCornerShape(18.dp), 0.12f).frost(18.dp, tint = C.toast, fallback = C.toast).padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row {
                    Text(text ?: "", style = T.body.copy(fontSize = T.small.fontSize * 14 / 13), modifier = Modifier.weight(1f))
                    Text("%${(progress * 100).toInt()}", style = T.small.copy(fontSize = T.small.fontSize * 14 / 13))
                }
                Bar(listOf(progress to C.accent), 4)
            }
        }
    }
}

/** Ortada açılan onay ya da ad girme penceresi. */
@Composable
fun AppDialog(
    title: String, body: String? = null, input: String? = null,
    confirm: String, danger: Boolean = false, secret: Boolean = false, onDismiss: () -> Unit, onOk: (String) -> Unit,
) {
    var value by remember { mutableStateOf(TextFieldValue(input ?: "", TextRange(0, (input ?: "").substringBeforeLast('.', input ?: "").length))) }
    val focus = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().warmShadow(24.dp, RoundedCornerShape(28.dp), 0.18f).glass(28.dp, fill = C.dialog, line = C.glassLine).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(title, style = T.h2.copy(fontSize = T.h2.fontSize * 19 / 16))
            if (body != null) Text(body, style = T.body.copy(fontSize = T.small.fontSize * 14 / 13, color = C.muted, lineHeight = T.body.fontSize * 1.45f))
            if (input != null) {
                Box(Modifier.fillMaxWidth().height(52.dp).glass(16.dp, fill = C.bg).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    BasicTextField(
                        value, { value = it }, singleLine = true,
                        textStyle = T.body.copy(fontSize = T.body.fontSize * 16 / 15),
                        cursorBrush = SolidColor(C.accent),
                        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text),
                        keyboardActions = KeyboardActions(onDone = { onOk(value.text) }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                LaunchedEffect(Unit) { focus.requestFocus() }
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(50.dp).glass(16.dp).tap(16.dp, onDismiss), contentAlignment = Alignment.Center) { Text("Vazgeç", style = T.bodyM) }
                Box(
                    Modifier.weight(1f).height(50.dp).background(if (danger) C.danger else C.ink, RoundedCornerShape(16.dp)).tap(16.dp) { onOk(value.text) },
                    contentAlignment = Alignment.Center,
                ) { Text(confirm, style = T.bodyM.copy(color = C.onInk, fontWeight = FontWeight.SemiBold)) }
            }
        }
    }
}

/** Alt çubuk yerine gelen işlem çubuğu (seçim ya da yapıştırma). */
data class BarAction(val label: String, val d: String, val danger: Boolean = false, val onClick: () -> Unit)

@Composable
fun ActionBar(actions: List<BarAction>) {
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(12.dp), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.fillMaxWidth().height(72.dp).warmShadow(18.dp, RoundedCornerShape(28.dp)).frost(28.dp, tint = C.glass, fallback = C.glass)
                .clickable(remember { MutableInteractionSource() }, null) {}.padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            actions.forEach { a ->
                val col = if (a.danger) C.danger else C.text
                Column(
                    Modifier.weight(1f).fillMaxHeight().tap(20.dp, a.onClick),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                ) {
                    Glyph(a.d, col)
                    Text(a.label, style = T.tiny.copy(color = col, fontWeight = FontWeight.Medium), maxLines = 1)
                }
            }
        }
    }
}

/** Kopyala/taşı sonrası: hedef klasöre gidip yapıştırma çubuğu. */
@Composable
fun PasteBar(text: String, confirm: String, onCancel: () -> Unit, onPaste: () -> Unit) {
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(12.dp), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.fillMaxWidth().height(72.dp).warmShadow(18.dp, RoundedCornerShape(28.dp)).frost(28.dp, tint = C.glass, fallback = C.glass)
                .clickable(remember { MutableInteractionSource() }, null) {}.padding(start = 18.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text, style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13), modifier = Modifier.weight(1f), maxLines = 2)
            Box(Modifier.height(48.dp).tap(16.dp, onCancel).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Text("Vazgeç", style = T.bodyM.copy(color = C.muted)) }
            Box(Modifier.height(52.dp).background(C.ink, RoundedCornerShape(18.dp)).tap(18.dp, onPaste).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                Text(confirm, style = T.bodyM.copy(color = C.onInk, fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

/** Sağ altta "yeni klasör" düğmesi (alt panelin olmadığı ağ klasöründe). */
@Composable
fun Fab(onClick: () -> Unit) {
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(end = 20.dp, bottom = 24.dp), contentAlignment = Alignment.BottomEnd) {
        Box(Modifier.size(56.dp).warmShadow(16.dp, RoundedCornerShape(20.dp)).background(C.ink, RoundedCornerShape(20.dp)).tap(20.dp, onClick), contentAlignment = Alignment.Center) {
            Glyph("M12 5v14M5 12h14", C.onInk, stroke = 2.2f)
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


/** Tasarımdaki ortak eğri: cubic-bezier(0.2, 0.8, 0.2, 1). */
val RafEase = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/** İlk görünüşte yumuşakça belirir ve hafifçe büyür (tam ekran katmanlar için). */
@Composable
fun PopIn(content: @Composable () -> Unit) {
    val a = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, androidx.compose.animation.core.tween(300, easing = RafEase)) }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = a.value; val sc = 0.96f + 0.04f * a.value; scaleX = sc; scaleY = sc }) { content() }
}

/**
 * Alt ekran değişiminde ileri/geri geçiş: [depth] artıyorsa 28 dp sağdan, azalıyorsa soldan, solarak (380 ms).
 * [key] değişmedikçe içerik yeniden canlandırılmaz.
 */
@Composable
fun SlideIn(key: Any, depth: Int, content: @Composable () -> Unit) {
    val last = remember { intArrayOf(depth) }
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { 28.dp.toPx() }
    androidx.compose.runtime.key(key) {
        val dir = remember { if (depth >= last[0]) 1f else -1f }
        val a = remember { androidx.compose.animation.core.Animatable(0f) }
        LaunchedEffect(Unit) { last[0] = depth; a.animateTo(1f, androidx.compose.animation.core.tween(380, easing = RafEase)) }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = a.value; translationX = (1f - a.value) * px * dir }) { content() }
    }
}


/** Etiket oluşturma/düzenleme penceresi: ad, renk ve (düzenlerken) Sil. */
@Composable
fun TagDialog(title: String, name: String, color: Int, onDismiss: () -> Unit, onDelete: (() -> Unit)?, onSave: (String, Int) -> Unit) {
    var value by remember { mutableStateOf(TextFieldValue(name, TextRange(name.length))) }
    var col by remember { mutableStateOf(color) }
    val focus = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().warmShadow(24.dp, RoundedCornerShape(28.dp), 0.18f).glass(28.dp, fill = C.dialog, line = C.glassLine).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(title, style = T.h2.copy(fontSize = T.h2.fontSize * 19 / 16))
            Box(Modifier.fillMaxWidth().height(52.dp).glass(16.dp, fill = C.bg).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                if (value.text.isEmpty()) Text("Etiket adı", style = T.body.copy(color = C.muted, fontSize = T.body.fontSize * 16 / 15))
                BasicTextField(
                    value, { value = it }, singleLine = true,
                    textStyle = T.body.copy(fontSize = T.body.fontSize * 16 / 15),
                    cursorBrush = SolidColor(C.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (value.text.isNotBlank()) onSave(value.text, col) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
            LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TagColors.indices.forEach { i ->
                    val on = i == col
                    val ring by androidx.compose.animation.animateColorAsState(if (on) C.text else Color.Transparent, androidx.compose.animation.core.tween(200, easing = RafEase), label = "renk")
                    Box(Modifier.size(32.dp).border(2.dp, ring, RoundedCornerShape(16.dp)).padding(4.dp).background(tagColor(i), RoundedCornerShape(12.dp)).tap(12.dp) { col = i })
                }
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onDelete != null) Box(Modifier.height(50.dp).glass(16.dp).tap(16.dp, onDelete).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Glyph(Ic.trash, C.danger, size = 20.dp)
                }
                Box(Modifier.weight(1f).height(50.dp).glass(16.dp).tap(16.dp, onDismiss), contentAlignment = Alignment.Center) { Text("Vazgeç", style = T.bodyM) }
                Box(
                    Modifier.weight(1f).height(50.dp).background(if (value.text.isBlank()) C.fillDark else C.ink, RoundedCornerShape(16.dp))
                        .tap(16.dp) { if (value.text.isNotBlank()) onSave(value.text, col) },
                    contentAlignment = Alignment.Center,
                ) { Text("Kaydet", style = T.bodyM.copy(color = C.onInk, fontWeight = FontWeight.SemiBold)) }
            }
        }
    }
}

/** Etiket hapı: renk noktası, ad ve isteğe bağlı sayı. */
@Composable
fun TagChip(name: String, color: Color, count: Int? = null, on: Boolean = false, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    val fill by androidx.compose.animation.animateColorAsState(if (on) C.accentSoft else C.glass, androidx.compose.animation.core.tween(200, easing = RafEase), label = "hap")
    Row(
        Modifier.height(36.dp).glass(18.dp, fill = fill, line = if (on) color else C.glassLine).tapLong(18.dp, onLong, onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(4.dp)))
        Text(name, style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13))
        if (count != null) Text("$count", style = T.tiny)
    }
}

/** "+ Yeni etiket" hapı. */
@Composable
fun NewTagChip(onClick: () -> Unit) {
    Row(
        Modifier.height(36.dp).border(1.dp, C.glassLine, RoundedCornerShape(18.dp)).tap(18.dp, onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Glyph("M12 5v14M5 12h14", C.accent, size = 16.dp, stroke = 2f)
        Text("Yeni etiket", style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13, color = C.accent))
    }
}
