package com.lexi.raf.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

private val pathCache = HashMap<String, Path>()
private fun path(d: String): Path = pathCache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

private const val PAPER = "M10 3h17l9 9v27a3 3 0 0 1-3 3H10a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3z"
private const val FOLD = "M27 3v6a3 3 0 0 0 3 3h6z"
private const val FOLDER_BACK = "M4 12a4 4 0 0 1 4-4h9l4 4h15a4 4 0 0 1 4 4v16a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4z"
private const val FOLDER_FRONT = "M4 17h36v15a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4z"

/**
 * Renkli kâğıt simgesi (Claude Design önizlemesi · A): türün renginde köşesi kıvrık kâğıt, beyaz iç işaret
 * ve altta uzantı etiketi; klasörlerde dolu klasör, özel klasörlerde kendi rengi ve küçük işareti.
 */
@Composable
fun FileArt(isDir: Boolean, ext: String, name: String, size: Dp) {
    val tm = rememberTextMeasurer()
    val kind = remember(isDir, ext, name) { if (isDir) null else FileArtStyle.of(ext) }
    val folder = remember(isDir, name) { if (isDir) FileArtStyle.folder(name) else null }
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 44f
        scale(s, s, pivot = Offset.Zero) {
            if (folder != null) {
                val (c, mark) = folder
                drawPath(path(FOLDER_BACK), lerp(c, Color.Black, 0.22f))
                drawPath(path(FOLDER_FRONT), c)
                drawLine(Color.White.copy(alpha = 0.3f), Offset(4f, 17f), Offset(40f, 17f), 1f)
                if (mark != null) translate(16f, 20f) {
                    scale(0.5f, 0.5f, pivot = Offset.Zero) {
                        drawPath(path(mark), Color.White, style = Stroke(3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            } else if (kind != null) {
                drawPath(path(PAPER), kind.color)
                drawPath(path(FOLD), Color.White.copy(alpha = 0.45f))
                kind.inner?.let { d ->
                    translate(10f, if (kind.label.isEmpty()) 12f else 9f) {
                        drawPath(path(d), Color.White, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
                if (kind.label.isNotEmpty()) {
                    val r = tm.measure(kind.label, TextStyle(fontSize = (6.6f).sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 0.2.sp, fontFamily = Inter))
                    // Metin ölçüsü ekran birimindedir; 44'lük ızgaraya çevir
                    val w = r.size.width / s; val h = r.size.height / s
                    translate(21.5f - w / 2f, 37.2f - h / 2f) {
                        scale(1f / s, 1f / s, pivot = Offset.Zero) { drawText(r) }
                    }
                }
            }
        }
    }
}
