package com.lexi.raf.ui

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.dp
import com.lexi.raf.data.Crumb
import com.lexi.raf.data.Entry
import com.lexi.raf.data.Sort
import com.lexi.raf.data.gridMeta
import com.lexi.raf.data.meta

/** Klasör içeriğinin yüklenme durumu. */
sealed class DirState {
    data object Loading : DirState()
    data object Denied : DirState()
    data class Ready(val items: List<Entry>) : DirState()
}

@Composable
fun BrowserScreen(
    title: String,
    crumbs: List<Crumb>,
    state: DirState,
    sort: Sort, sortRev: Boolean = false,
    grid: Boolean,
    onBack: () -> Unit,
    onCrumb: (Crumb) -> Unit,
    onSort: () -> Unit,
    onToggleView: () -> Unit,
    onOpen: (Entry) -> Unit,
    onAllow: () -> Unit,
    selected: Set<String>,
    onLong: (Entry) -> Unit,
    onMore: (Entry) -> Unit,
    onStartSelect: () -> Unit,
    onEndSelect: () -> Unit,
    onSelectAll: () -> Unit,
    onDual: (() -> Unit)? = null,
    tagDots: (String) -> List<Color> = { emptyList() },
    emptyText: Pair<String, String> = "Dosya bulunamadı" to "Bu türde dosya yok.",
    navKey: String = "", animate: Boolean = true,
) {
    val selecting = selected.isNotEmpty()
    Column(Modifier.fillMaxSize()) {
        if (selecting) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoundButton(Ic.close, onEndSelect)
                Text("${selected.size} seçildi", style = T.h1s, modifier = Modifier.weight(1f))
                Box(Modifier.height(44.dp).tap(22.dp, onSelectAll).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text("Tümü", style = T.bodyM.copy(color = C.accent, fontWeight = FontWeight.SemiBold, fontSize = T.small.fontSize * 14 / 13))
                }
            }
        } else TopBar(title, onBack) {
            if (onDual != null) RoundButton("M4 5h16v6H4zM4 13h16v6H4z", onDual)
            if (state is DirState.Ready && state.items.isNotEmpty()) {
                Box(Modifier.height(44.dp).glass(22.dp).tap(22.dp, onStartSelect).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text("Seç", style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13))
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            val crumbState = rememberLazyListState()
            LaunchedEffect(crumbs.size) { if (crumbs.isNotEmpty()) crumbState.scrollToItem(crumbs.lastIndex) }
            LazyRow(Modifier.weight(1f), state = crumbState, verticalAlignment = Alignment.CenterVertically) {
                itemsIndexed(crumbs) { i, c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (i > 0) Text("›", style = T.small.copy(color = C.faint))
                        Box(Modifier.heightIn(min = 44.dp).tap(8.dp) { onCrumb(c) }.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                            Text(c.label, style = T.small.copy(color = if (i == crumbs.lastIndex) C.text else C.muted, fontWeight = T.bodyM.fontWeight))
                        }
                    }
                }
            }
            Row(Modifier.heightIn(min = 44.dp).tap(22.dp, onSort).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Glyph(Ic.sort, C.soft, size = 20.dp)
                Text("${sort.label} ${sort.arrow(sortRev)}", style = T.small.copy(color = C.soft, fontWeight = T.bodyM.fontWeight))
            }
            Box(Modifier.size(44.dp).tap(22.dp, onToggleView), contentAlignment = Alignment.Center) {
                Glyph(if (grid) Ic.list else Ic.grid, C.soft, size = 20.dp)
            }
        }

        val pad = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 180.dp)
        // Klasör içi geçiş: derine inerken 26 dp sağdan, çıkarken soldan, solarak (340 ms)
        val shift = with(LocalDensity.current) { 26.dp.roundToPx() }
        val ease = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
        AnimatedContent(
            navKey to state, contentKey = { it.first }, label = "klasor",
            transitionSpec = {
                if (!animate) EnterTransition.None togetherWith ExitTransition.None
                else {
                    val deeper = targetState.first.length >= initialState.first.length
                    (slideInHorizontally(tween(340, easing = ease)) { if (deeper) shift else -shift } + fadeIn(tween(340, easing = ease))) togetherWith fadeOut(tween(140))
                }
            },
        ) { (_, state) ->
            when (state) {
                DirState.Loading -> Skeleton()
                DirState.Denied -> EmptyState(Ic.warn, C.danger, "Dosyalara erişilemiyor", "Depolama izni verilmediği için klasörler gösterilemiyor.", "İzin ver", onAllow)
                is DirState.Ready -> when {
                    state.items.isEmpty() -> if (crumbs.isEmpty()) EmptyState(Ic.search, C.accent, emptyText.first, emptyText.second)
                        else EmptyState(Ic.folder, C.accent, "Bu klasör boş", "Buraya taşıdığın dosyalar burada görünür.")
                    grid -> LazyVerticalGrid(GridCells.Fixed(2), contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.items, key = { it.file.path }) { e ->
                            val on = e.file.path in selected
                            Column(
                                Modifier.fillMaxWidth().heightIn(min = 128.dp)
                                    .glass(20.dp, fill = if (on) C.accentSoft else C.glass, line = if (on) C.accent else C.glassLine)
                                    .tapLong(20.dp, { onLong(e) }) { onOpen(e) }.padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ItemBadge(e.isDir, e.ext)
                                    Box(Modifier.weight(1f))
                                    if (selecting) CheckDot(on)
                                    else Box(Modifier.size(44.dp).tap(22.dp) { onMore(e) }, contentAlignment = Alignment.Center) { Glyph(Ic.more, C.muted, stroke = 2.6f) }
                                }
                                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(e.name, style = T.bodyM.copy(fontSize = T.small.fontSize * 14 / 13), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(e.gridMeta(), style = T.tiny)
                                        tagDots(e.file.path).forEach { Box(Modifier.size(7.dp).background(it, RoundedCornerShape(4.dp))) }
                                    }
                                }
                            }
                        }
                    }
                    else -> LazyColumn(contentPadding = pad, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(state.items, key = { it.file.path }) { e ->
                            ItemRow(
                                e.isDir, e.ext, e.name, e.meta(), selecting = selecting, selected = e.file.path in selected,
                                onLong = { onLong(e) }, onMore = { onMore(e) }, dots = tagDots(e.file.path),
                            ) { onOpen(e) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Skeleton() {
    Column(Modifier.padding(horizontal = 12.dp).alpha(0.8f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(0.62f, 0.48f, 0.7f, 0.4f, 0.56f).forEach { w ->
            Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(44.dp).background(C.track, RoundedCornerShape(14.dp)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.fillMaxWidth(w).height(12.dp).background(C.glassLine, RoundedCornerShape(6.dp)))
                    Box(Modifier.width(90.dp).height(10.dp).background(C.glass, RoundedCornerShape(5.dp)))
                }
            }
        }
    }
}
