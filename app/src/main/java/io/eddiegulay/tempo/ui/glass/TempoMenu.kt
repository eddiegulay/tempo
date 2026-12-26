package io.eddiegulay.tempo.ui.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.eddiegulay.tempo.i18n.LocalStrings
import io.eddiegulay.tempo.ui.theme.LocalTempoColors
import io.eddiegulay.tempo.ui.theme.Mincho
import io.eddiegulay.tempo.ui.theme.TempoShapes
import io.eddiegulay.tempo.ui.theme.pressable
import kotlin.math.roundToInt

class MenuEntry(val label: String, val onClick: () -> Unit)

private class OpenMenu(val entries: List<MenuEntry>, val alignEnd: Boolean, val onDismiss: () -> Unit)

@Stable
private class MenuHostState {
    var menu by mutableStateOf<OpenMenu?>(null)
    var owner: Any? = null
    var anchor by mutableStateOf<Rect?>(null)
}

private val LocalMenuHost = staticCompositionLocalOf<MenuHostState?> { null }

/**
 * A menu hanging from its parent layout. In Washi it is Material's own popup. That popup is a separate
 * window, which glass cannot see out of, so in Material Glass [GlassMenuHost] draws it in the page.
 */
@Composable
fun TempoMenu(expanded: Boolean, onDismiss: () -> Unit, entries: List<MenuEntry>, alignEnd: Boolean = false) {
    val c = LocalTempoColors.current
    val host = LocalMenuHost.current
    if (!c.overWallpaper || host == null) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            shape = TempoShapes.Card,
            containerColor = c.bgSolid,
        ) {
            entries.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(entry.label, style = TextStyle(fontFamily = Mincho, color = c.ink)) },
                    onClick = {
                        onDismiss()
                        entry.onClick()
                    },
                )
            }
        }
        return
    }
    if (!expanded) return
    val owner = remember { Any() }
    Box(
        Modifier.onGloballyPositioned { self ->
            if (host.owner === owner) host.anchor = self.parentLayoutCoordinates?.boundsInRoot()
        },
    )
    SideEffect {
        host.owner = owner
        host.menu = OpenMenu(entries, alignEnd, onDismiss)
    }
    DisposableEffect(host) {
        onDispose {
            if (host.owner === owner) {
                host.owner = null
                host.menu = null
                host.anchor = null
            }
        }
    }
}

/** Draws [content] and, over it, whichever [TempoMenu] is open inside it. */
@Composable
fun GlassMenuHost(content: @Composable BoxScope.() -> Unit) {
    val host = remember { MenuHostState() }
    val pane = rememberGlassPane()
    val menu = host.menu
    val anchor = host.anchor
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .glassSource(pane.takeIf { menu != null })
                .then(if (menu != null) Modifier.clearAndSetSemantics { } else Modifier),
        ) {
            CompositionLocalProvider(LocalMenuHost provides host) { content() }
        }
        if (menu != null) {
            BackHandler(onBack = menu.onDismiss)
            Box(Modifier.fillMaxSize().pointerInput(menu) { detectTapGestures { menu.onDismiss() } }) {
                if (anchor != null) MenuPanel(menu, anchor, pane)
            }
        }
    }
}

@Composable
private fun MenuPanel(menu: OpenMenu, anchor: Rect, pane: GlassPane?) {
    val c = LocalTempoColors.current
    val s = LocalStrings.current
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing
    val closed = remember { Animatable(1f) }
    val press = remember { { closed.value } }
    LaunchedEffect(Unit) { closed.animateTo(0f, tween(180)) }
    val look = textGlassLook(c, 18.dp).copy(
        tint = c.bgSolid.copy(alpha = if (c.isDark) 0.62f else 0.68f),
        pressScale = 0.90f,
    )
    Column(
        Modifier
            .layout { measurable, constraints ->
                val margin = 8.dp.roundToPx()
                val left = insets.getLeft(density, direction) + margin
                val right = constraints.maxWidth - insets.getRight(density, direction) - margin
                val top = insets.getTop(density) + margin
                val bottom = constraints.maxHeight - insets.getBottom(density) - margin
                val panel = measurable.measure(
                    constraints.copy(minWidth = 0, minHeight = 0, maxWidth = right - left, maxHeight = bottom - top),
                )
                val x = if (menu.alignEnd) anchor.right.roundToInt() - panel.width else anchor.left.roundToInt()
                val below = anchor.bottom.roundToInt()
                val y = if (below + panel.height <= bottom) below else anchor.top.roundToInt() - panel.height
                layout(constraints.maxWidth, constraints.maxHeight) {
                    panel.place(
                        x.coerceIn(left, (right - panel.width).coerceAtLeast(left)),
                        y.coerceIn(top, (bottom - panel.height).coerceAtLeast(top)),
                    )
                }
            }
            .floatingGlass(pane, c, look, press)
            .graphicsLayer {
                alpha = 1f - closed.value
                val scale = 1f + (look.pressScale - 1f) * closed.value
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) { detectTapGestures { } }
            .semantics { paneTitle = s.search.menu }
            .width(IntrinsicSize.Max)
            .widthIn(min = 168.dp, max = 300.dp)
            .verticalScroll(rememberScrollState())
            .padding(6.dp),
    ) {
        menu.entries.forEach { entry ->
            Text(
                text = entry.label,
                style = TextStyle(fontFamily = Mincho, fontSize = 16.sp, color = c.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .pressable(TempoShapes.Row, role = Role.Button) {
                        menu.onDismiss()
                        entry.onClick()
                    }
                    .wrapContentHeight(Alignment.CenterVertically)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}
