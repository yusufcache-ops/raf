package com.lexi.raf.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.staticCompositionLocalOf
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexi.raf.R

/** Claude Design · "Dosya yöneticisi · koyu cam, lila vurgu" */
object C {
    val bg = Color(0xFF0B0A12)
    val text = Color(0xFFF3F1FA)
    val muted = Color(0xFFA9A4BD)
    val faint = Color(0xFF8F8AA6)
    val soft = Color(0xFFD9D3EE)
    val accent = Color(0xFFB79CFF)
    val accentSoft = Color(0x26B79CFF)
    val onAccent = Color(0xFF14101F)
    val danger = Color(0xFFFFA8A8)
    val dangerText = Color(0xFFFFD9D9)
    val seg1 = Color(0xFFEDE4FF)
    val seg3 = Color(0xFF7C5CE0)
    val seg4 = Color(0xFF4B3C8F)
    val glass = Color(0x0FFFFFFF)       // rgba(255,255,255,.06)
    val glassLine = Color(0x1AFFFFFF)   // rgba(255,255,255,.1)
    val divider = Color(0x14FFFFFF)     // rgba(255,255,255,.08)
    val track = Color(0x14FFFFFF)
    val bar = Color(0xB8141120)         // gezinme çubuğu rgba(20,17,32,.72)
    val sheet = Color(0xF0181526)       // rgba(24,21,38,.94)
    val dialog = Color(0xF71C182C)      // rgba(28,24,44,.97)
    val toast = Color(0xF0241F38)       // rgba(36,31,56,.94)
    val scrim = Color(0x9905040A)
}

val Grotesk = FontFamily(
    Font(R.font.spacegrotesk_medium, FontWeight.Medium),
    Font(R.font.spacegrotesk_semibold, FontWeight.SemiBold),
)
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

object T {
    val h1 = TextStyle(fontFamily = Grotesk, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, letterSpacing = (-0.3).sp, color = C.text)
    val h1s = TextStyle(fontFamily = Grotesk, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = C.text)
    val h2 = TextStyle(fontFamily = Grotesk, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = C.text)
    val big = TextStyle(fontFamily = Grotesk, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, letterSpacing = (-0.7).sp, color = C.text)
    val badge = TextStyle(fontFamily = Grotesk, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.44.sp, color = C.soft)
    val body = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = C.text)
    val bodyM = body.copy(fontWeight = FontWeight.Medium)
    val small = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = C.muted)
    val tiny = TextStyle(fontFamily = Inter, fontSize = 12.sp, color = C.muted)
    val section = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = C.muted)
}

@Composable
fun RafTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = C.accent, onPrimary = C.onAccent, background = C.bg, onBackground = C.text,
        surface = C.bg, onSurface = C.text, onSurfaceVariant = C.muted, error = C.danger,
    )
    MaterialTheme(colorScheme = colors, typography = Typography(bodyLarge = T.body, bodyMedium = T.body), content = content)
}

/** Koyu zemin ve iki yumuşak ışık (sol üstte lila, sağ altta mavi). */
@Composable
fun Backdrop(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(C.bg)) {
        Canvas(Modifier.fillMaxSize()) {
            val r1 = 220.dp.toPx()
            val c1 = Offset(-140.dp.toPx() + r1, -150.dp.toPx() + r1)
            drawCircle(Brush.radialGradient(listOf(Color(0x6B8C64FF), Color.Transparent), c1, r1 * 0.92f), r1, c1)
            val r2 = 230.dp.toPx()
            val c2 = Offset(size.width + 170.dp.toPx() - r2, size.height + 170.dp.toPx() - r2)
            drawCircle(Brush.radialGradient(listOf(Color(0x525060E6), Color.Transparent), c2, r2 * 0.92f), r2, c2)
        }
        content()
    }
}

/** Cam kart: yarı saydam beyaz zemin ve ince kenar. */
fun Modifier.glass(radius: Dp, fill: Color = C.glass, line: Color = C.glassLine): Modifier {
    val s = RoundedCornerShape(radius)
    return this.background(fill, s).border(1.dp, line, s)
}

/** Bulanıklığın kaynağı (ekran içeriği). Kaynağın kendi içinde null olur: orada düz cam kullanılır. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

/**
 * Buzlu cam: arkasındaki içeriği bulanıklaştırır (alt çubuk, paneller, bildirim kartları).
 * Bulanıklık kullanılamıyorsa [fallback] dolgusuyla düz cama döner.
 */
fun Modifier.frost(shape: Shape, tint: Color, fallback: Color, line: Color? = C.glassLine): Modifier = composed {
    val haze = LocalHaze.current
    val base = if (haze == null) Modifier.background(fallback, shape)
    else Modifier.clip(shape).hazeChild(haze, HazeStyle(backgroundColor = C.bg, tint = HazeTint(tint), blurRadius = 22.dp, noiseFactor = 0f))
    if (line == null) this.then(base) else this.then(base).border(1.dp, line, shape)
}

fun Modifier.frost(radius: Dp, tint: Color, fallback: Color): Modifier = frost(RoundedCornerShape(radius), tint, fallback)

/** Etiket renkleri (sıra TAG_NAMES ile aynı): kırmızı, mavi, yeşil, turuncu, pembe. */
val TagColors = listOf(Color(0xFFFF8A8A), Color(0xFF8AB4FF), Color(0xFF7EE0A1), Color(0xFFFFC078), Color(0xFFF5A3D6))
