package com.lexi.raf.ui

import com.lexi.raf.data.extOf

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexi.raf.data.TextFiles
import com.lexi.raf.sizeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Metin düzenleyici: dosyayı açar, değiştirip kaydeder. Kaydedilmemiş değişiklik varken çıkmadan önce sorar.
 * 1 MB'tan büyük dosyalar yalnızca okunur (ilk kısmı gösterilir).
 */
@Composable
fun TextEditor(file: File, onBack: () -> Unit, onShare: () -> Unit, onSaved: () -> Unit) {
    var loaded by remember(file) { mutableStateOf<TextFiles.Loaded?>(null) }
    var error by remember(file) { mutableStateOf<String?>(null) }
    var text by remember(file) { mutableStateOf("") }
    var saved by remember(file) { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var askLeave by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val dirty = loaded?.editable == true && text != saved

    LaunchedEffect(file) {
        val r = withContext(Dispatchers.IO) { runCatching { TextFiles.load(file) } }
        r.onSuccess { loaded = it; text = it.text; saved = it.text }.onFailure { error = it.message ?: "Dosya açılamadı" }
    }
    LaunchedEffect(note) { if (note != null) { kotlinx.coroutines.delay(2000); note = null } }

    fun save(then: () -> Unit = {}) {
        val l = loaded ?: return
        if (saving) return
        saving = true
        val content = text
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { TextFiles.save(file, content, l.lineEnding) } }
            saving = false
            r.onSuccess { saved = content; note = "Kaydedildi"; onSaved(); then() }.onFailure { note = it.message ?: "Kaydedilemedi" }
        }
    }
    fun leave() { if (dirty) askLeave = true else onBack() }
    BackHandler { leave() }

    Box(Modifier.fillMaxSize().background(C.bg).clickable(remember { MutableInteractionSource() }, null) {}) {
        Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoundButton(Ic.back, ::leave)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(file.name, style = T.h2.copy(fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        when {
                            note != null -> note!!
                            loaded?.editable == false -> "Salt okunur · ${sizeText(file.length())}"
                            dirty -> "Kaydedilmedi"
                            else -> "Metin · ${sizeText(file.length())}"
                        },
                        style = T.small.copy(color = if (dirty && note == null) C.accent else C.muted),
                    )
                }
                if (loaded?.editable == true) {
                    Box(
                        Modifier.height(44.dp).background(if (dirty) C.ink else C.fill, RoundedCornerShape(22.dp)).tap(22.dp) { if (dirty) save() }.padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(if (saving) "Kaydediliyor…" else "Kaydet", style = T.bodyM.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (dirty) C.onInk else C.muted)) }
                } else RoundButton(Ic.share, onShare)
            }
            val l = loaded
            val err = error
            when {
                err != null -> EmptyState(Ic.warn, C.danger, "Dosya açılamadı", err)
                l == null -> Text("Yükleniyor…", style = T.small, modifier = Modifier.padding(24.dp))
                else -> {
                    if (!l.editable) Text(
                        "Dosya düzenlemek için çok büyük (1 MB üstü). İlk kısmı gösteriliyor.",
                        style = T.small, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    )
                    val code = FileIc.isCode(extOf(file.name))
                    Box(
                        Modifier.weight(1f).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)
                            .glass(24.dp).verticalScroll(rememberScrollState()),
                    ) {
                        BasicTextField(
                            text, { if (l.editable) text = it },
                            readOnly = !l.editable,
                            textStyle = if (code) T.body.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.5.sp, color = C.text)
                                else T.body.copy(fontSize = 15.sp, lineHeight = 24.sp, color = C.text),
                            cursorBrush = SolidColor(C.accent),
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                        )
                    }
                }
            }
        }
    }

    if (askLeave) AppDialog(
        title = "Değişiklikler kaydedilmedi",
        body = "Kaydetmeden çıkarsan yaptığın değişiklikler kaybolur.",
        confirm = "Kaydetmeden çık", danger = true,
        onDismiss = { askLeave = false },
    ) { askLeave = false; onBack() }
}
