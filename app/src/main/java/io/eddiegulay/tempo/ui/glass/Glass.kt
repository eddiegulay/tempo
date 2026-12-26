package io.eddiegulay.tempo.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.eddiegulay.tempo.ui.theme.LocalTempoColors
import io.eddiegulay.tempo.ui.theme.TempoColors
import kotlin.math.ceil

/** How a pane looks. [pressScale] and [pressedCorner] are where a full press takes its shape. */
data class GlassLook(
    val tint: Color,
    val edge: Color,
    val corner: Dp,
    val bottomCorner: Dp = corner,
    val bevel: Dp = 13.dp,
    val extrusion: Dp = 4.dp,
    val strength: Dp = 38.dp,
    val aberration: Dp = 7.dp,
    val blur: Dp = 3.dp,
    val pressScale: Float = 1f,
    val pressedCorner: Dp = corner,
)

/** Glass that carries sentences rather than icons: more blur and more body, so what is behind recedes. */
fun textGlassLook(colors: TempoColors, corner: Dp, bottomCorner: Dp = corner) = GlassLook(
    tint = colors.bgSolid.copy(alpha = 0.76f),
    edge = colors.hair,
    corner = corner,
    bottomCorner = bottomCorner,
    blur = 10.dp,
)

/** Ties one [glassSource] to the one [glass] floating over it. They must be siblings, never nested. */
@Stable
class GlassPane internal constructor() {
    internal var sourceLayer: GraphicsLayer? = null
    internal var sourceOrigin by mutableStateOf(Offset.Zero)
    internal var shape by mutableStateOf<(Density.() -> RoundRect?)?>(null)
}

/** Null when the style is not glass or the device cannot run the shader (before Android 13). */
@Composable
fun rememberGlassPane(): GlassPane? {
    val glass = LocalTempoColors.current.overWallpaper &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    return remember(glass) { if (glass) GlassPane() else null }
}

/** Records this content for [pane] and leaves out the part the glass covers. */
fun Modifier.glassSource(pane: GlassPane?): Modifier =
    if (pane == null) this else this then GlassSourceElement(pane)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun Modifier.glass(pane: GlassPane, look: GlassLook, press: () -> Float = { 0f }): Modifier =
    this then GlassElement(pane, look, press)

private data class GlassSourceElement(val pane: GlassPane) : ModifierNodeElement<GlassSourceNode>() {
    override fun create() = GlassSourceNode(pane)
    override fun update(node: GlassSourceNode) = node.update(pane)
}

private class GlassSourceNode(private var pane: GlassPane) :
    Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    private var layer: GraphicsLayer? = null
    private val hole = Path()

    fun update(next: GlassPane) {
        if (next === pane) return
        pane.sourceLayer = null
        pane = next
        invalidateDraw()
    }

    override fun onDetach() {
        pane.sourceLayer = null
        layer?.let { currentValueOf(LocalGraphicsContext).releaseGraphicsLayer(it) }
        layer = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        pane.sourceOrigin = coordinates.positionInRoot()
    }

    override fun ContentDrawScope.draw() {
        val content = layer
            ?: currentValueOf(LocalGraphicsContext).createGraphicsLayer().also { layer = it }
        content.record { this@draw.drawContent() }
        pane.sourceLayer = content

        val covered = pane.shape?.invoke(this)
        if (covered == null) {
            drawLayer(content)
            return
        }
        hole.rewind()
        hole.addRoundRect(covered.translate(-pane.sourceOrigin))
        clipPath(hole, ClipOp.Difference) { drawLayer(content) }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class GlassElement(
    private val pane: GlassPane,
    private val look: GlassLook,
    private val press: () -> Float,
) : ModifierNodeElement<GlassNode>() {
    override fun create() = GlassNode(pane, look, press)
    override fun update(node: GlassNode) = node.update(pane, look, press)
    override fun hashCode() = 31 * pane.hashCode() + look.hashCode()
    override fun equals(other: Any?) =
        other is GlassElement && other.pane === pane && other.look == look && other.press === press
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class GlassNode(
    private var pane: GlassPane,
    private var look: GlassLook,
    private var press: () -> Float,
) : Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    private var bounds by mutableStateOf<Rect?>(null)
    private var layer: GraphicsLayer? = null
    private val shader = RuntimeShader(GlassShaderSource)
    private val outline = Path()
    private val shapeInRoot: Density.() -> RoundRect? = { shapeInRoot() }

    override fun onAttach() {
        pane.shape = shapeInRoot
    }

    override fun onDetach() {
        if (pane.shape === shapeInRoot) pane.shape = null
        bounds = null
        layer?.let { currentValueOf(LocalGraphicsContext).releaseGraphicsLayer(it) }
        layer = null
    }

    fun update(pane: GlassPane, look: GlassLook, press: () -> Float) {
        if (pane !== this.pane) {
            this.pane.shape = null
            this.pane = pane
        }
        this.look = look
        this.press = press
        // A new lambda identity would re-trigger the source on every recomposition for nothing.
        if (pane.shape !== shapeInRoot) pane.shape = shapeInRoot
        invalidateDraw()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        bounds = Rect(coordinates.positionInRoot(), coordinates.size.toSize())
    }

    private fun Density.shapeInRoot(): RoundRect? {
        val rest = bounds ?: return null
        val pressed = press().coerceAtLeast(0f)
        val grow = (look.pressScale - 1f) * pressed / 2f
        val rect = Rect(
            rest.left - rest.width * grow,
            rest.top - rest.height * grow,
            rest.right + rest.width * grow,
            rest.bottom + rest.height * grow,
        )
        fun corner(at: Dp): CornerRadius {
            val limit = minOf(rect.width, rect.height) / 2f
            val from = at.toPx().coerceAtMost(limit)
            val to = if (look.pressScale == 1f) from else look.pressedCorner.toPx()
            return CornerRadius((from + (to - from) * pressed).coerceIn(0f, limit))
        }
        val top = corner(look.corner)
        val bottom = corner(look.bottomCorner)
        return RoundRect(rect, top, top, bottom, bottom)
    }

    override fun ContentDrawScope.draw() {
        val rest = bounds
        val shape = shapeInRoot()
        if (rest != null && shape != null) drawGlass(rest, shape)
        drawContent()
    }

    private fun ContentDrawScope.drawGlass(rest: Rect, shape: RoundRect) {
        val surface = layer
            ?: currentValueOf(LocalGraphicsContext).createGraphicsLayer().also { layer = it }
        val blur = look.blur.toPx()
        val reach = ceil(look.strength.toPx() + look.aberration.toPx() + blur)
        val area = Rect(shape.left - reach, shape.top - reach, shape.right + reach, shape.bottom + reach)

        surface.record(size = IntSize(ceil(area.width).toInt(), ceil(area.height).toInt())) {
            val offset = pane.sourceOrigin - area.topLeft
            pane.sourceLayer?.let { source -> translate(offset.x, offset.y) { drawLayer(source) } }
        }
        shader.setFloatUniform("center", area.width / 2f, area.height / 2f)
        shader.setFloatUniform("halfSize", shape.width / 2f, shape.height / 2f)
        shader.setFloatUniform(
            "radii",
            shape.topLeftCornerRadius.x,
            shape.topRightCornerRadius.x,
            shape.bottomRightCornerRadius.x,
            shape.bottomLeftCornerRadius.x,
        )
        shader.setFloatUniform("tint", look.tint.red, look.tint.green, look.tint.blue, look.tint.alpha)
        shader.setFloatUniform("extrusion", look.extrusion.toPx())
        shader.setFloatUniform("bevelWidth", look.bevel.toPx())
        shader.setFloatUniform("strength", look.strength.toPx())
        shader.setFloatUniform("aberration", look.aberration.toPx())
        surface.renderEffect = RenderEffect.createChainEffect(
            RenderEffect.createRuntimeShaderEffect(shader, "background"),
            RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP),
        ).asComposeRenderEffect()

        val left = area.left - rest.left
        val top = area.top - rest.top
        // Android runs a shader effect over the whole clip, so without this one a small pane would
        // shade the entire screen on every frame.
        clipRect(left, top, left + area.width, top + area.height) {
            translate(left, top) { drawLayer(surface) }
        }
        outline.rewind()
        outline.addRoundRect(shape.translate(-rest.topLeft))
        drawPath(outline, look.edge, style = Stroke(0.5.dp.toPx()))
    }
}

private fun RoundRect.translate(by: Offset): RoundRect = copy(
    left = left + by.x,
    top = top + by.y,
    right = right + by.x,
    bottom = bottom + by.y,
)
