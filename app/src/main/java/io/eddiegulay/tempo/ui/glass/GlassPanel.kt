package io.eddiegulay.tempo.ui.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.eddiegulay.tempo.ui.theme.TempoColors

/**
 * Glass that lies still: a fill and a lit rim, with nothing sampled from behind, so a list can have
 * one per row. A panel spanning several lazy rows is drawn a slice at a time: each row passes whether
 * it is the [first] or [last]. Draws nothing in Washi.
 */
fun Modifier.glassPanel(
    colors: TempoColors,
    first: Boolean = true,
    last: Boolean = true,
    corner: Dp = 18.dp,
    ruleInset: Dp = 56.dp,
    tint: Color = Color.Transparent,
): Modifier {
    if (!colors.overWallpaper) return this
    val dark = colors.isDark
    val body = if (dark) colors.bgSolid.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.42f)
    val sheen = Color.White.copy(alpha = if (dark) 0.075f else 0.20f)
    val rimTop = Color.White.copy(alpha = if (dark) 0.34f else 0.95f)
    val rimSide = if (dark) Color.White.copy(alpha = 0.10f) else colors.ink.copy(alpha = 0.10f)
    return drawWithCache {
        val radius = CornerRadius(corner.toPx())
        val stroke = 1.dp.toPx()
        // Overshooting past an inner edge squares it off; the clip then hides the overshoot.
        val top = if (first) 0f else -2 * radius.y
        val bottom = if (last) size.height else size.height + 2 * radius.y
        val rim = if (first) {
            Brush.verticalGradient(listOf(rimTop, rimSide), startY = 0f, endY = radius.y * 1.4f)
        } else {
            Brush.verticalGradient(listOf(rimSide, rimSide))
        }
        onDrawBehind {
            clipRect {
                val at = Offset(0f, top)
                val area = Size(size.width, bottom - top)
                drawRoundRect(body, at, area, radius)
                drawRoundRect(tint, at, area, radius)
                drawRoundRect(sheen, at, area, radius)
                drawRoundRect(
                    rim,
                    Offset(stroke / 2, top + stroke / 2),
                    Size(size.width - stroke, bottom - top - stroke),
                    radius,
                    style = Stroke(stroke),
                )
                if (!first) {
                    drawLine(
                        colors.hair.copy(alpha = colors.hair.alpha * 0.5f),
                        Offset(ruleInset.toPx(), 0f),
                        Offset(size.width - 12.dp.toPx(), 0f),
                        stroke,
                    )
                }
            }
        }
    }
}

/** A card's fill: a glass panel in Material Glass, the plain [TempoColors.card] tint in [shape] in Washi. */
fun Modifier.cardFill(
    colors: TempoColors,
    shape: Shape = RectangleShape,
    corner: Dp = 18.dp,
    tint: Color = Color.Transparent,
): Modifier =
    if (colors.overWallpaper) glassPanel(colors, corner = corner, tint = tint) else background(colors.card, shape)

/** A floating glass bar or menu. Without the shader it is a nearly solid tint, so its text stays clear. */
fun Modifier.floatingGlass(
    pane: GlassPane?,
    colors: TempoColors,
    look: GlassLook,
    press: () -> Float = { 0f },
): Modifier {
    if (pane != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return glass(pane, look, press)
    val shape = RoundedCornerShape(look.corner)
    return clip(shape)
        .background(colors.bgSolid.copy(alpha = 0.94f))
        .border(0.5.dp, look.edge, shape)
}
