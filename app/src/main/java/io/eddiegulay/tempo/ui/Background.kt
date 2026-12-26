package io.eddiegulay.tempo.ui

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import io.eddiegulay.tempo.ui.theme.TempoColors
import java.util.Random

/**
 * Paints the Tempo backdrop: a top-anchored radial washi gradient (paper) or solid black (AMOLED),
 * with a faint multiplied paper-grain tile on top in paper mode.
 *
 * The prototype used an SVG `feTurbulence` filter; we approximate it with a small cached noise
 * bitmap tiled across the surface and composited with [BlendMode.Multiply] at the theme's grain
 * opacity, which gives the same subtle tooth without per-frame cost.
 */
fun Modifier.tempoBackground(colors: TempoColors): Modifier = drawWithCache {
    val grain: ImageBitmap? = if (colors.grainOpacity > 0f) noiseTile() else null

    // Both palettes are a top-centre radial wash now: cream for paper, warm charcoal for sumi.
    val gradient = Brush.radialGradient(
        0.00f to colors.bgStops[0],
        0.58f to colors.bgStops[1],
        1.00f to colors.bgStops[2],
        center = Offset(size.width / 2f, 0f),
        radius = size.height * 1.15f,
    )

    // Paper darkens its tooth (Multiply); dark washi lifts it toward the light (Screen), so the
    // grain reads as fibre catching light instead of muddying the charcoal.
    val grainBlend = if (colors.isDark) BlendMode.Screen else BlendMode.Multiply

    onDrawBehind {
        drawRect(gradient)

        if (grain != null) {
            val tw = grain.width.toFloat()
            val th = grain.height.toFloat()
            var y = 0f
            while (y < size.height) {
                var x = 0f
                while (x < size.width) {
                    drawImage(
                        image = grain,
                        topLeft = Offset(x, y),
                        alpha = colors.grainOpacity,
                        blendMode = grainBlend,
                    )
                    x += tw
                }
                y += th
            }
        }
    }
}

/** The MaterialGlass page: a veil over the system wallpaper. [alpha] is read at draw time. */
fun Modifier.wallpaperVeil(colors: TempoColors, alpha: () -> Float): Modifier =
    drawBehind { drawRect(colors.bgSolid, alpha = alpha()) }

/**
 * The wallpaper's representative colours, empty when the system does not know them. Only these are
 * readable: the wallpaper's pixels need all-files access from Android 13.
 */
@Composable
fun rememberWallpaperColors(): List<Color> {
    val context = LocalContext.current
    val manager = remember(context) { WallpaperManager.getInstance(context) }
    var colors by remember(manager) { mutableStateOf(manager.homeColors()) }
    DisposableEffect(manager) {
        val listener = WallpaperManager.OnColorsChangedListener { _, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0) colors = manager.homeColors()
        }
        manager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
        onDispose { manager.removeOnColorsChangedListener(listener) }
    }
    return colors
}

private fun WallpaperManager.homeColors(): List<Color> {
    val found = getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return emptyList()
    return listOfNotNull(found.primaryColor, found.secondaryColor, found.tertiaryColor)
        .map { Color(it.toArgb()) }
}

/**
 * Frosted "wet wrinkled paper" fill for the floating dock when it overlays a sub-screen. The capsule
 * turns into a heavy-but-translucent paper panel: the list behind reads through, muted and diffused;
 * a multiplied grain pass scores it with creases; and a soft top-down sheen gives the wet highlight.
 *
 * Meant to be applied after a `clip(shape)` so the texture is masked to the capsule. Reuses the same
 * cached [noiseTile] as [tempoBackground] for a consistent paper tooth.
 */
fun Modifier.wetPaper(colors: TempoColors): Modifier = drawWithCache {
    val grain = noiseTile()
    // Heavy translucency: enough body to read as paper, sheer enough to see the content behind.
    val base = (if (colors.isDark) colors.bgSolid else colors.bgStops[1]).copy(alpha = 0.60f)
    // Wet sheen — a faint light wash fading from the top edge.
    val sheen = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (colors.isDark) 0.05f else 0.14f),
        1f to Color.Transparent,
    )

    onDrawBehind {
        drawRect(base)
        drawRect(sheen)

        if (colors.grainOpacity == 0f) return@onDrawBehind

        // Wrinkle creases: the grain tile multiplied a touch heavier than the backdrop's.
        val tw = grain.width.toFloat()
        val th = grain.height.toFloat()
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                drawImage(
                    image = grain,
                    topLeft = Offset(x, y),
                    alpha = if (colors.isDark) 0.08f else 0.14f,
                    blendMode = BlendMode.Multiply,
                )
                x += tw
            }
            y += th
        }
    }
}

/** Deterministic grayscale noise tile, generated once per surface size and cached by drawWithCache. */
private fun noiseTile(dim: Int = 140, seed: Long = 7L): ImageBitmap {
    val rnd = Random(seed)
    val pixels = IntArray(dim * dim) {
        val v = rnd.nextInt(256)
        android.graphics.Color.argb(255, v, v, v)
    }
    val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, dim, 0, 0, dim, dim)
    return bmp.asImageBitmap()
}
