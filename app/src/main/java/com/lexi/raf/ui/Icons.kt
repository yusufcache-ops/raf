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
fun Glyph(d: String, tint: Color, size: Dp = 22.dp, stroke: Float = 1.6f, modifier: Modifier = Modifier, fill: Boolean = false) {
    Icon(Ic.vector(d, stroke, fill), contentDescription = null, tint = tint, modifier = modifier.size(size))
}

/** Sade tema dosya simgeleri: tür -> (çizim, renk). Eşleşmeyen her şey "Bilinmeyen tür". */
object FileIc {
    const val txt = "M7 3h7l5 5v13H7zM14 3v5h5M10 12h6M10 15h6M10 18h4"
    const val doc = "M7 3h7l5 5v13H7zM14 3v5h5M10 11.5h3M10 14.5h6M10 17.5h6"
    const val pdf = "M7 3h7l5 5v13H7zM14 3v5h5M10 12.5h6v5h-6z"
    const val xls = "M7 3h7l5 5v13H7zM14 3v5h5M10 12h6v6h-6zM10 15h6M13 12v6"
    const val ppt = "M7 3h7l5 5v13H7zM14 3v5h5M10.5 18v-2.5M13 18v-6M15.5 18v-4"
    const val img = "M4 5h16v14H4zM4 16l4-4 4 4 3-3 5 5M15 9.5h.01"
    const val vid = "M4 5h16v14H4zM10 9l5 3-5 3z"
    const val aud = "M9 18V6l10-2v12M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0zM19 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z"
    const val zip = "M7 3h7l5 5v13H7zM14 3v5h5M11 11h1.5M11 13.5h1.5M11 16h1.5v2.5H11z"
    const val apk = "M12 3l8 4v10l-8 4-8-4V7zM4 7l8 4 8-4M12 11v10"
    const val file = "M7 3h7l5 5v13H7zM14 3v5h5"
    const val fDown = "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM12 10v5M10 13l2 2 2-2"
    const val fImg = "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM8 16l3-3 2 2 2-2 2 2"
    const val fVid = "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM11 11l4 2.5-4 2.5z"
    const val fAud = "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM11 16v-5l4-1v5M11 16a1 1 0 1 1-2 0 1 1 0 0 1 2 0M15 15a1 1 0 1 1-2 0 1 1 0 0 1 2 0"
    const val fDoc = "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM9 12h6M9 15h4"
    const val fZip = "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM12 9v1.5M12 12v1.5M11 15h2v2h-2z"
    const val sd = "M7 3h8l3 3v15H7zM10 3v4M13 3v4"
    const val code = "M7 3h7l5 5v13H7zM14 3v5h5M11.2 12.5c-1 0-1 .8-1 1.3s0 1.2-1 1.2c1 0 1 .7 1 1.2s0 1.3 1 1.3M12.8 12.5c1 0 1 .8 1 1.3s0 1.2 1 1.2c-1 0-1 .7-1 1.2s0 1.3-1 1.3"
    const val html = "M7 3h7l5 5v13H7zM14 3v5h5M10.5 13l-2 2 2 2M13.5 13l2 2-2 2"
    const val css = "M7 3h7l5 5v13H7zM14 3v5h5M11.1 12.5l-.6 5M13.7 12.5l-.6 5M9.8 14.2h5M9.4 16h5"
    const val data = "M7 3h7l5 5v13H7zM14 3v5h5M10 13h.01M10 16h.01M12.5 13h3.5M12.5 16h3.5"
    const val db = "M5 6c0-1.7 3.1-3 7-3s7 1.3 7 3v12c0 1.7-3.1 3-7 3s-7-1.3-7-3zM5 6c0 1.7 3.1 3 7 3s7-1.3 7-3M5 12c0 1.7 3.1 3 7 3s7-1.3 7-3"
    const val font = "M7 3h7l5 5v13H7zM14 3v5h5M10 18l2-6 2 6M10.7 16h2.6"
    const val pc = "M4 5h16v11H4zM9 20h6M12 16v4"
    const val usb = "M9 3h6v5H9zM7 8h10v8a4 4 0 0 1-4 4h-2a4 4 0 0 1-4-4zM11 5.5h.01M13 5.5h.01"

    private fun c(light: Long, dark: Long) = if (C.dark) Color(dark) else Color(light)
    val pdfC get() = c(0xFFA12B2B, 0xFFE88A80)
    val xlsC get() = c(0xFF3F6B4A, 0xFF8FC29C)
    val pptC get() = c(0xFF7F5714, 0xFFD9B36A)
    val imgC get() = c(0xFF3D5F8A, 0xFF8FB4E0)
    val vidC get() = c(0xFF6B4A8A, 0xFFB99AD9)
    val audC get() = c(0xFF2F6F6F, 0xFF7CC4C4)
    val othC get() = c(0xFF4A463F, 0xFFCFC8BA)
    val codeC get() = c(0xFF8A3D62, 0xFFE09ABB)
    val sdC get() = c(0xFF3D4F7A, 0xFF9DAEDD)
    val usbC get() = c(0xFF8A3D62, 0xFFE09ABB)

    /** Uzantıya göre (büyük/küçük fark etmez) simge ve renk. */
    fun of(ext: String): Pair<String, Color> = when (ext.lowercase().replace('ı', 'i').replace("i̇", "i")) {
        "txt", "md", "log", "ini", "cfg", "conf", "srt" -> txt to othC
        "js", "ts", "jsx", "tsx", "py", "kt", "kts", "java", "c", "cpp", "h", "hpp", "sh", "php", "go", "rs", "swift", "dart", "rb", "lua", "gradle" -> code to codeC
        "html", "htm", "xml", "svg" -> html to codeC
        "css", "scss", "sass", "less" -> css to codeC
        "json", "yaml", "yml", "toml" -> data to codeC
        "db", "sql", "sqlite", "sqlite3" -> db to othC
        "ttf", "otf", "woff", "woff2" -> font to othC
        "doc", "docx", "odt", "rtf" -> doc to othC
        "pdf" -> pdf to pdfC
        "xls", "xlsx", "csv", "ods" -> xls to xlsC
        "ppt", "pptx", "odp" -> ppt to pptC
        "jpg", "jpeg", "png", "gif", "webp", "heic", "bmp" -> img to imgC
        "mp4", "mkv", "webm", "mov", "avi", "3gp" -> vid to vidC
        "mp3", "wav", "ogg", "m4a", "flac", "aac", "opus" -> aud to audC
        "zip", "rar", "7z", "tar", "gz", "xz", "bz2" -> zip to othC
        "apk", "xapk", "apks", "apkm" -> apk to othC
        else -> file to othC
    }

    /** Özel klasörler kendi simgesini ve rengini alır (Android'in standart adları ve Türkçe karşılıkları). */
    fun folder(name: String): Pair<String, Color> = when (name.lowercase()) {
        "download", "downloads", "indirilenler", "i̇ndirilenler" -> fDown to xlsC
        "pictures", "dcim", "camera", "screenshots", "görseller" -> fImg to imgC
        "movies", "videolar", "videos" -> fVid to vidC
        "music", "müzik", "podcasts", "ringtones", "notifications", "alarms", "recordings" -> fAud to audC
        "documents", "belgeler" -> fDoc to pptC
        "arşivler", "archives" -> fZip to othC
        else -> Ic.folder to C.accent
    }

    /** Kod ailesi metin önizlemesinde eş aralıklı yazıyla açılır. */
    fun isCode(ext: String): Boolean = of(ext).first.let { it == code || it == html || it == css || it == data }
}

/** A · Renkli kâğıt: dosya türleri için renk, iç işaret ve uzantı etiketi. */
object FileArtStyle {
    data class Kind(val color: Color, val inner: String?, val label: String)
    private const val P_DOC = "M8 12h8M8 15h8M8 18h5"
    private const val P_PDF = "M8 14h8M8 17h5"
    private const val P_XLS = "M8 12h8v6H8zM8 15h8M12 12v6"
    private const val P_PPT = "M9 18v-3M12 18v-6M15 18v-4"
    private const val P_ZIP = "M12 9v1.5M12 12v1.5M11 15h2v2.5h-2z"
    private const val P_AUD = "M10.5 17.5V11l5-1v6M10.5 17.5a1.5 1.5 0 1 1-3 0 1.5 1.5 0 0 1 3 0M15.5 16a1.5 1.5 0 1 1-3 0 1.5 1.5 0 0 1 3 0"
    private const val P_APK = "M12 7l5 2.5v5L12 17l-5-2.5v-5zM7 9.5l5 2.5 5-2.5M12 12v5"
    private const val P_CODE = "M10 11l-2.5 3 2.5 3M14 11l2.5 3-2.5 3"
    private const val P_IMG = "M7.5 17l3-3 2 2 2-2 2 3M14.5 11.5h.01"
    private const val P_VID = "M10.5 11.5l4 2.5-4 2.5z"
    private const val P_DB = "M8 11c0-.8 1.8-1.5 4-1.5s4 .7 4 1.5v6c0 .8-1.8 1.5-4 1.5s-4-.7-4-1.5zM8 11c0 .8 1.8 1.5 4 1.5s4-.7 4-1.5M8 14c0 .8 1.8 1.5 4 1.5s4-.7 4-1.5"
    private const val P_FONT = "M9.5 18l2.5-7 2.5 7M10.4 15.5h3.2"

    fun of(ext: String): Kind {
        val e = ext.lowercase().replace('ı', 'i').replace("i̇", "i")
        fun k(c: Long, p: String?, l: String = e.uppercase().take(4)) = Kind(Color(c), p, l)
        return when (e) {
            "pdf" -> k(0xFFC0392B, P_PDF)
            "doc", "docx", "odt", "rtf" -> k(0xFF2F5DA8, P_DOC, "DOC")
            "xls", "xlsx", "csv", "ods" -> k(0xFF2E7D4F, P_XLS, if (e == "csv") "CSV" else "XLS")
            "ppt", "pptx", "odp" -> k(0xFFC2611F, P_PPT, "PPT")
            "txt", "md", "log", "ini", "cfg", "conf", "srt" -> k(0xFF6B665D, P_DOC)
            "zip", "rar", "7z", "tar", "gz", "xz", "bz2" -> k(0xFF8A6A1F, P_ZIP)
            "mp3", "wav", "ogg", "m4a", "flac", "aac", "opus" -> k(0xFF2F7F7F, P_AUD)
            "apk", "xapk", "apks", "apkm" -> k(0xFF5E8A2E, P_APK)
            "jpg", "jpeg", "png", "gif", "webp", "heic", "bmp" -> k(0xFF3D5F8A, P_IMG)
            "mp4", "mkv", "webm", "mov", "avi", "3gp" -> k(0xFF6B4A8A, P_VID)
            "js", "ts", "jsx", "tsx", "py", "kt", "kts", "java", "c", "cpp", "h", "hpp", "sh", "php", "go", "rs", "swift", "dart", "rb", "lua", "gradle",
            "html", "htm", "xml", "svg", "css", "scss", "sass", "less", "json", "yaml", "yml", "toml" -> k(0xFF8A3D62, P_CODE)
            "db", "sql", "sqlite", "sqlite3" -> k(0xFF4A5A6B, P_DB)
            "ttf", "otf", "woff", "woff2" -> k(0xFF5B4E7A, P_FONT)
            else -> k(0xFF8A8478, null, if (e.isEmpty() || e == "dosya") "" else e.uppercase().take(4))
        }
    }

    /** Özel klasörün rengi ve ön kapağındaki küçük işaret. */
    fun folder(name: String): Pair<Color, String?> = when (name.lowercase()) {
        "download", "downloads", "indirilenler", "i̇ndirilenler" -> Color(0xFF3F6B4A) to Ic.downloads
        "pictures", "dcim", "camera", "screenshots", "görseller" -> Color(0xFF3D5F8A) to Ic.images
        "movies", "videolar", "videos" -> Color(0xFF6B4A8A) to Ic.videos
        "music", "müzik", "podcasts", "ringtones", "notifications", "alarms", "recordings" -> Color(0xFF2F6F6F) to Ic.music
        "documents", "belgeler" -> Color(0xFF7F5714) to Ic.docs
        "arşivler", "archives" -> Color(0xFF4A463F) to Ic.archives
        else -> Color(0xFFA8492B) to null
    }
}
