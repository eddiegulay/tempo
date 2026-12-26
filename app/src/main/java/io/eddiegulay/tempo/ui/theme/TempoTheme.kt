package io.eddiegulay.tempo.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import io.eddiegulay.tempo.data.TempoStyle
import io.eddiegulay.tempo.data.TempoTheme

/**
 * The two Tempo palettes.
 *
 *  - "paper" — 白練 ivory wash, cooler sumi ink, 朱 accent (the only warm mark), faint grain.
 *  - "sumi" — the same materials on a cool charcoal wash.
 *
 * Colours are exposed through [LocalTempoColors] so every screen reads the active theme without
 * threading it through every call site.
 */
@Immutable
data class TempoColors(
    val isDark: Boolean,
    /** Solid fill for AMOLED and a safe fallback / window background. */
    val bgSolid: Color,
    /** Three stops of the paper radial gradient (top-centre origin). */
    val bgStops: List<Color>,
    val card: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val hair: Color,
    val accent: Color,
    val enso: Color,
    /** Grain overlay opacity; 0 disables the noise pass (AMOLED). */
    val grainOpacity: Float,
    /** The page is the user's wallpaper under a veil of [bgSolid], not a painted ground. */
    val overWallpaper: Boolean = false,
)

private val PaperInk = Color(0xFF2B2B2B)

val PaperColors = TempoColors(
    isDark = false,
    bgSolid = Color(0xFFF7F4EE),
    bgStops = listOf(Color(0xFFFEFCF7), Color(0xFFF7F4EE), Color(0xFFEEEAE2)),
    card = PaperInk.copy(alpha = 0.035f),
    // Cooler sumi so the page is ivory, not peach. Soft/faint stay alpha-of-ink so hairlines and
    // the seal keep one pigment. Faint cannot hit 4.5:1 without becoming Soft — 0.54 is ~3.3:1.
    ink = Color(0xFF2F2C28),
    inkSoft = PaperInk.copy(alpha = 0.66f),
    inkFaint = PaperInk.copy(alpha = 0.54f),
    hair = PaperInk.copy(alpha = 0.10f),
    accent = Color(0xFFC24A38),
    enso = PaperInk.copy(alpha = 0.06f),
    grainOpacity = 0.05f,
)

private val SumiInk = Color(0xFFECE7DB)

// Cool charcoal wash (top-centre, like paper). Grain is a Screen blend in dark mode
// (see Background.kt) so fibres catch light rather than muddy the ground.
val SumiColors = TempoColors(
    isDark = true,
    bgSolid = Color(0xFF161513),
    bgStops = listOf(Color(0xFF1C1B19), Color(0xFF161513), Color(0xFF121110)),
    card = SumiInk.copy(alpha = 0.05f),
    ink = Color(0xFFE4DFD4),
    inkSoft = SumiInk.copy(alpha = 0.72f),
    inkFaint = SumiInk.copy(alpha = 0.48f),
    hair = SumiInk.copy(alpha = 0.16f),
    accent = Color(0xFFD45A42),
    enso = SumiInk.copy(alpha = 0.07f),
    grainOpacity = 0.05f,
)

/**
 * MaterialGlass. [TempoColors.bgSolid] stays opaque because dialogs and exported cards fill with it;
 * only the page itself is see-through. The soft inks are heavier than washi's because the ground
 * under the veil can be any colour, black and white included.
 */
val GlassPaperColors = PaperColors.copy(
    inkSoft = PaperInk.copy(alpha = 0.80f),
    inkFaint = PaperInk.copy(alpha = 0.72f),
    hair = PaperInk.copy(alpha = 0.16f),
    grainOpacity = 0f,
    overWallpaper = true,
)

val GlassSumiColors = SumiColors.copy(
    inkSoft = SumiInk.copy(alpha = 0.78f),
    inkFaint = SumiInk.copy(alpha = 0.67f),
    hair = SumiInk.copy(alpha = 0.20f),
    grainOpacity = 0f,
    overWallpaper = true,
)

fun tempoColors(style: TempoStyle, theme: TempoTheme): TempoColors = when (style) {
    TempoStyle.Washi -> if (theme == TempoTheme.Sumi) SumiColors else PaperColors
    TempoStyle.MaterialGlass -> if (theme == TempoTheme.Sumi) GlassSumiColors else GlassPaperColors
}

/** The heaviest veil over the wallpaper, readable whatever is behind it. */
const val PageVeil = 0.80f

private const val HomeVeilMin = 0.30f
private const val PageVeilMin = 0.55f

/** Home carries one line of small text, so its veil can be the thinnest. */
fun homeVeil(colors: TempoColors, wallpaper: List<Color>): Float =
    readableVeil(colors, wallpaper, colors.inkSoft, HomeVeilMin)

fun listVeil(colors: TempoColors, wallpaper: List<Color>): Float =
    readableVeil(colors, wallpaper, colors.inkFaint, PageVeilMin)

/**
 * The thinnest veil, from [min] up, that keeps [ink] at 4.5:1 over every one of [wallpaper]'s
 * colours, since text can land on any of them. An unknown wallpaper gets the full [PageVeil].
 */
private fun readableVeil(colors: TempoColors, wallpaper: List<Color>, ink: Color, min: Float): Float {
    if (wallpaper.isEmpty()) return PageVeil
    var veil = min
    while (veil < PageVeil) {
        val readable = wallpaper.all { behind ->
            val ground = colors.bgSolid.copy(alpha = veil).compositeOver(behind)
            contrastRatio(ink.compositeOver(ground), ground) >= 4.5f
        }
        if (readable) return veil
        veil += 0.02f
    }
    return PageVeil
}

private fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

val LocalTempoColors = staticCompositionLocalOf { PaperColors }
