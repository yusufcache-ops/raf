package com.lexi.raf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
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

/**
 * Claude Design · "Raf: sade tema" — açık krem ve koyu, iki renk seti.
 * [dark] değişince bu renkleri okuyan her şey yeniden çizilir.
 */
object C {
    var dark by mutableStateOf(false)
    private fun c(light: Long, dark: Long) = if (this.dark) Color(dark) else Color(light)
    val bg: Color get() = c(0xFFF6F3EC, 0xFF1A1815)
    val text: Color get() = c(0xFF1F1D1A, 0xFFF3EEE4)
    val muted: Color get() = c(0xFF6B665D, 0xFFA8A297)
    val faint: Color get() = c(0xFF8A8478, 0xFF8A8478)
    val soft: Color get() = c(0xFF4A463F, 0xFFCFC8BA)
    val accent: Color get() = c(0xFFA8492B, 0xFFD9825F)
    val accentSoft: Color get() = c(0x1FA8492B, 0x2ED9825F)
    val onAccent: Color get() = c(0xFFFFFDF8, 0xFF24211D)
    val ink: Color get() = c(0xFF1F1D1A, 0xFFF3EEE4)
    val onInk: Color get() = c(0xFFFFFDF8, 0xFF24211D)
    val danger: Color get() = c(0xFFA12B2B, 0xFFE88A80)
    val dangerText: Color get() = c(0xFF7A1F1F, 0xFFF2B5AD)
    val dangerBg: Color get() = c(0xFFF6E3DF, 0xFF3A2320)
    val dangerLine: Color get() = c(0xFFE3B9B1, 0xFF6B3A34)
    val seg1: Color get() = c(0xFF1F1D1A, 0xFFF3EEE4)
    val seg3: Color get() = c(0xFFA8492B, 0xFFD9825F)
    val seg4: Color get() = c(0xFFC98F73, 0xFFC98F73)
    val segOther: Color get() = c(0xFFB9B1A0, 0xFF6B655B)
    val glass: Color get() = c(0xFFFFFDF8, 0xFF24211D)
    val glassLine: Color get() = c(0xFFE4DED2, 0xFF38342E)
    val fill: Color get() = c(0xFFEDE8DD, 0xFF2E2A25)
    val fillDark: Color get() = c(0xFFD8D1C3, 0xFF4A453D)
    val checkOff: Color get() = c(0xFFB9B1A0, 0xFF6B655B)
    val divider: Color get() = c(0xFFE4DED2, 0xFF38342E)
    val track: Color get() = c(0xFFE4DED2, 0xFF38342E)
    val bar: Color get() = c(0xFFFFFDF8, 0xFF24211D)
    val sheet: Color get() = c(0xFFFFFDF8, 0xFF24211D)
    val dialog: Color get() = c(0xFFFFFDF8, 0xFF24211D)
    val toast: Color get() = c(0xFFFFFDF8, 0xFF24211D)
    val scrim: Color get() = c(0x611F1D1A, 0x8C000000)
    val shadow: Color get() = c(0xFF463418, 0xFF000000)
    val knob: Color get() = c(0xFFFFFDF8, 0xFFF3EEE4)
}

val Serif = FontFamily(Font(R.font.newsreader_medium, FontWeight.Medium))
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

object T {
    val h1: TextStyle get() = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 30.sp, letterSpacing = (-0.3).sp, color = C.text)
    val h1s: TextStyle get() = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 22.sp, color = C.text)
    val h2: TextStyle get() = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = C.text)
    val big: TextStyle get() = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 36.sp, letterSpacing = (-0.4).sp, color = C.text)
    val badge: TextStyle get() = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.44.sp, color = C.soft)
    val body: TextStyle get() = TextStyle(fontFamily = Inter, fontSize = 15.sp, lineHeight = 19.5.sp, color = C.text)
    val bodyM: TextStyle get() = body.copy(fontWeight = FontWeight.Medium)
    val small: TextStyle get() = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = C.muted)
    val tiny: TextStyle get() = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = C.muted)
    val section: TextStyle get() = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = C.muted)
}

@Composable
fun RafTheme(content: @Composable () -> Unit) {
    val colors = if (C.dark) darkColorScheme(
        primary = C.accent, onPrimary = C.onAccent, background = C.bg, onBackground = C.text,
        surface = C.bg, onSurface = C.text, onSurfaceVariant = C.muted, error = C.danger,
    ) else lightColorScheme(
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
    this.shadow(radius, shape, ambientColor = C.shadow.copy(alpha = if (C.dark) 0.45f else alpha), spotColor = C.shadow.copy(alpha = if (C.dark) 0.45f else alpha * 2))

fun Modifier.frost(radius: Dp, tint: Color, fallback: Color): Modifier = frost(RoundedCornerShape(radius), tint, fallback)

/** Etiket renkleri (sıra TAG_NAMES ile aynı): kırmızı, mavi, yeşil, turuncu, pembe. */
val TagColors: List<Color> get() = if (C.dark) listOf(Color(0xFFE88A80), Color(0xFF8FB4E0), Color(0xFF8FC29C), Color(0xFFD9B36A), Color(0xFFE09ABB))
    else listOf(Color(0xFFC0392B), Color(0xFF3D5F8A), Color(0xFF3F6B4A), Color(0xFFC77A1E), Color(0xFFA0457A))
