package io.eddiegulay.tempo.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * Contrast of the three ink roles on each solid ground. Alpha inks are flattened onto the ground
 * first — that is the colour a reader actually sees.
 */
class TempoColorsTest {

    @Test
    fun `paper ink roles clear their floors on the ivory ground`() {
        assertContrast(PaperColors.ink, PaperColors.bgSolid, 7.0)
        assertContrast(PaperColors.inkSoft, PaperColors.bgSolid, 4.5)
        assertContrast(PaperColors.inkFaint, PaperColors.bgSolid, 3.0)
    }

    @Test
    fun `sumi ink roles clear their floors on the charcoal ground`() {
        assertContrast(SumiColors.ink, SumiColors.bgSolid, 7.0)
        assertContrast(SumiColors.inkSoft, SumiColors.bgSolid, 4.5)
        assertContrast(SumiColors.inkFaint, SumiColors.bgSolid, 3.0)
    }

    @Test
    fun `glass ink roles clear their floors over black and white wallpapers`() {
        for (colors in listOf(GlassPaperColors, GlassSumiColors)) {
            for (wallpaper in listOf(Color.Black, Color.White)) {
                val ground = flatten(colors.bgSolid.copy(alpha = PageVeil), wallpaper)
                assertContrast(colors.ink, ground, 7.0)
                assertContrast(colors.inkSoft, ground, 4.5)
                assertContrast(colors.inkFaint, ground, 3.0)
            }
        }
    }

    @Test
    fun `home veil thins over a friendly wallpaper and thickens over a hostile one`() {
        assertTrue(homeVeil(GlassSumiColors, listOf(Color.Black)) < 0.35f)
        for ((colors, hostile) in listOf(GlassPaperColors to Color.Black, GlassSumiColors to Color.White)) {
            val veil = homeVeil(colors, listOf(Color.Gray, hostile))
            assertContrast(colors.inkSoft, flatten(colors.bgSolid.copy(alpha = veil), hostile), 4.4)
        }
    }

    @Test
    fun `list veil keeps the faintest ink readable and never leaves its range`() {
        for (colors in listOf(GlassPaperColors, GlassSumiColors)) {
            for (step in 0..10) {
                val wallpaper = Color(step / 10f, step / 10f, step / 10f)
                val veil = listVeil(colors, listOf(wallpaper))
                assertTrue("$veil", veil in 0.55f..PageVeil)
                val ground = flatten(colors.bgSolid.copy(alpha = veil), wallpaper)
                assertContrast(colors.inkFaint, ground, if (veil < PageVeil) 4.4 else 3.0)
            }
        }
        assertTrue(listVeil(GlassSumiColors, listOf(Color.Black)) < 0.60f)
        assertTrue(listVeil(GlassPaperColors, listOf(Color.White)) < 0.60f)
    }
}

private fun assertContrast(ink: Color, ground: Color, floor: Double) {
    val ratio = contrast(flatten(ink, ground), ground)
    assertTrue("$ratio < $floor", ratio >= floor)
}

private fun flatten(ink: Color, ground: Color): Color {
    val a = ink.alpha
    return Color(
        red = ink.red * a + ground.red * (1f - a),
        green = ink.green * a + ground.green * (1f - a),
        blue = ink.blue * a + ground.blue * (1f - a),
    )
}

private fun contrast(a: Color, b: Color): Double {
    val lighter = maxOf(luminance(a), luminance(b))
    val darker = minOf(luminance(a), luminance(b))
    return (lighter + 0.05) / (darker + 0.05)
}

private fun luminance(color: Color): Double {
    fun channel(c: Float): Double {
        val s = c.toDouble()
        return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
}
