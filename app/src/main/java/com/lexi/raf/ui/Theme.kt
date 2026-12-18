package com.lexi.raf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.staticCompositionLocalOf
import dev.chrisbanes.haze.HazeState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexi.raf.R

/** Claude Design · "Raf: sade tema, açık krem" */
object C {
    val bg = Color(0xFFF6F3EC)          // Zemin
    val text = Color(0xFF1F1D1A)        // Metin
    val muted = Color(0xFF6B665D)       // İkincil metin
    val faint = Color(0xFF8A8478)
    val soft = Color(0xFF4A463F)        // Etiket metni
    val accent = Color(0xFFA8492B)      // Vurgu (kiremit)
    val accentSoft = Color(0x1FA8492B)  // Vurgu %12
    val onAccent = Color(0xFFFFFDF8)
    val ink = Color(0xFF1F1D1A)         // Birincil düğme zemini
    val onInk = Color(0xFFFFFDF8)
    val danger = Color(0xFFA12B2B)
    val dangerText = Color(0xFF7A1F1F)
    val dangerBg = Color(0xFFF6E3DF)
    val dangerLine = Color(0xFFE3B9B1)
    val seg1 = Color(0xFF1F1D1A)        // Görseller
    val seg3 = Color(0xFFA8492B)        // Videolar
    val seg4 = Color(0xFFC98F73)        // Belgeler
    val segOther = Color(0xFFB9B1A0)
    val glass = Color(0xFFFFFDF8)       // Yüzey
    val glassLine = Color(0xFFE4DED2)   // Çizgi
    val fill = Color(0xFFEDE8DD)        // Dolgu
    val fillDark = Color(0xFFD8D1C3)    // Koyu dolgu
    val checkOff = Color(0xFFB9B1A0)
    val divider = Color(0xFFE4DED2)
    val track = Color(0xFFE4DED2)
    val bar = Color(0xFFFFFDF8)
    val sheet = Color(0xFFFFFDF8)
    val dialog = Color(0xFFFFFDF8)
    val toast = Color(0xFFFFFDF8)
    val scrim = Color(0x611F1D1A)       // %38
    val shadow = Color(0xFF463418)      // sıcak gölge
}

val Serif = FontFamily(Font(R.font.newsreader_medium, FontWeight.Medium))
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

object T {
    val h1 = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 30.sp, letterSpacing = (-0.3).sp, color = C.text)
    val h1s = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 22.sp, color = C.text)
    val h2 = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = C.text)
    val big = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 36.sp, letterSpacing = (-0.4).sp, color = C.text)
    val badge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.44.sp, color = C.soft)
    val body = TextStyle(fontFamily = Inter, fontSize = 15.sp, lineHeight = 19.5.sp, color = C.text)
    val bodyM = body.copy(fontWeight = FontWeight.Medium)
    val small = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = C.muted)
    val tiny = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = C.muted)
    val section = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = C.muted)
}

@Composable
fun RafTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = C.accent, onPrimary = C.onAccent, background = C.bg, onBackground = C.text,
        surface = C.bg, onSurface = C.text, onSurfaceVariant = C.muted, error = C.danger,
    )
    MaterialTheme(colorScheme = colors, typography = Typography(bodyLarge = T.body, bodyMedium = T.body), content = content)
}

/** Düz krem zemin. */
@Composable
fun Backdrop(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(C.bg)) { content() }
}

/** Cam kart: yarı saydam beyaz zemin ve ince kenar. */
fun Modifier.glass(radius: Dp, fill: Color = C.glass, line: Color = C.glassLine): Modifier {
    val s = RoundedCornerShape(radius)
    return this.background(fill, s).border(1.dp, line, s)
}

/** Bulanıklığın kaynağı (ekran içeriği). Kaynağın kendi içinde null olur: orada düz cam kullanılır. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

/** Yüzen yüzey: düz krem kart, ince kenar (bu temada bulanıklık yok). */
fun Modifier.frost(shape: Shape, tint: Color, fallback: Color, line: Color? = C.glassLine): Modifier =
    if (line == null) this.background(C.glass, shape) else this.background(C.glass, shape).border(1.dp, line, shape)

/** Sıcak tonlu yumuşak gölge (alt panel, bildirim, pencere). */
fun Modifier.warmShadow(radius: Dp, shape: Shape, alpha: Float = 0.10f): Modifier =
    this.shadow(radius, shape, ambientColor = C.shadow.copy(alpha = alpha), spotColor = C.shadow.copy(alpha = alpha * 2))

fun Modifier.frost(radius: Dp, tint: Color, fallback: Color): Modifier = frost(RoundedCornerShape(radius), tint, fallback)

/** Etiket renkleri (sıra TAG_NAMES ile aynı): kırmızı, mavi, yeşil, turuncu, pembe. */
val TagColors = listOf(Color(0xFFC0392B), Color(0xFF3D5F8A), Color(0xFF3F6B4A), Color(0xFFC77A1E), Color(0xFFA0457A))
