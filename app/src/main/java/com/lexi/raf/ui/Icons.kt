package com.lexi.raf.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Tasarımdaki çizgi ikonları (24x24, yuvarlak uçlu kontur). */
object Ic {
    const val search = "M11 18a7 7 0 1 1 0-14 7 7 0 0 1 0 14zM20 20l-3.5-3.5"
    const val back = "M15 5l-7 7 7 7"
    const val chevron = "M9 5l7 7-7 7"
    const val folder = "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"
    const val home = "M4 11l8-7 8 7v8a1 1 0 0 1-1 1h-4v-6h-6v6H5a1 1 0 0 1-1-1z"
    const val settings = "M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM4 12h2M18 12h2M12 4v2M12 18v2M6.3 6.3l1.5 1.5M16.2 16.2l1.5 1.5M17.7 6.3l-1.5 1.5M7.8 16.2l-1.5 1.5"
    const val sort = "M4 7h13M4 12h9M4 17h5M17 11v8M14 16l3 3 3-3"
    const val list = "M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01"
    const val grid = "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z"
    const val check = "M5 12.5l4.5 4.5L19 7.5"
    const val warn = "M12 4l9 16H3zM12 10v4M12 17h.01"
    const val docs = "M7 3h7l5 5v13H7zM14 3v5h5M10 13h6M10 17h6"
    const val images = "M4 5h16v14H4zM4 16l4-4 4 4 3-3 5 5M15 9.5h.01"
    const val videos = "M4 6h11v12H4zM15 10l5-3v10l-5-3"
    const val music = "M9 18V6l10-2v12M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0zM19 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z"
    const val downloads = "M12 4v11M7 11l5 5 5-5M5 20h14"
    const val star = "M12 4l2.5 5 5.5.8-4 3.9.9 5.5-4.9-2.6-4.9 2.6.9-5.5-4-3.9 5.5-.8z"
    const val more = "M12 6h.01M12 12h.01M12 18h.01"
    const val close = "M6 6l12 12M18 6L6 18"
    const val copy = "M9 9h10v11H9zM5 15V4h10"
    const val move = "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM10 13h6M13.5 10.5L16 13l-2.5 2.5"
    const val share = "M12 15V4M8 8l4-4 4 4M5 13v6h14v-6"
    const val zip = "M4 5h16v4H4zM6 9v10h12V9M10 13h4"
    const val trash = "M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13"
    const val rename = "M4 20h4L19 9l-4-4L4 16zM13 7l4 4"
    const val openWith = "M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"
    const val archives = "M4 5h16v4H4zM6 9v10h12V9M10 13h4"

    private val cache = HashMap<String, ImageVector>()

    fun vector(d: String, stroke: Float = 1.8f, fill: Boolean = false): ImageVector = cache.getOrPut("$stroke|$fill|$d") {
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = if (fill) SolidColor(Color.Black) else null, stroke = SolidColor(Color.Black), strokeLineWidth = stroke,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            ).build()
    }
}

@Composable
fun Glyph(d: String, tint: Color, size: Dp = 22.dp, stroke: Float = 1.8f, modifier: Modifier = Modifier, fill: Boolean = false) {
    Icon(Ic.vector(d, stroke, fill), contentDescription = null, tint = tint, modifier = modifier.size(size))
}
