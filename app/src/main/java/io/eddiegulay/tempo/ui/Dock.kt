package io.eddiegulay.tempo.ui

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.eddiegulay.tempo.i18n.LocalStrings
import io.eddiegulay.tempo.ui.glass.GlassLook
import io.eddiegulay.tempo.ui.glass.GlassPane
import io.eddiegulay.tempo.ui.glass.glass
import io.eddiegulay.tempo.ui.theme.LocalTempoColors
import io.eddiegulay.tempo.ui.theme.TempoShapes
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The bottom dock: an iOS-style floating pill holding Home / Search / Notifications / 鍛錬, the
 * active tab in vermillion accent. The capsule reads as floating over content via a faint card fill
 * and a hairline border. A slim indicator sits below — long-pressing it requests the default-home role.
 *
 * **鍛錬 is a fourth button rather than a long-press on ホーム.** Two reasons, and the second is the
 * deciding one. A long-press is undiscoverable for a whole mode of the app — the clock's long-press
 * was reasonable for 集中 because 集中 hides everything anyway, but a workout log you are meant to
 * return to daily needs a place you can point at. And the pill *already* long-presses: the Row above
 * claims that gesture for the default-home role, so a long-press on a child button would sit inside
 * a parent that wants the same gesture, and which of the two won would depend on hit-test order.
 *
 * Four is still under the bar this dock sets for itself. A fifth would not be.
 *
 * The theme toggle no longer lives here; it moved to the Search screen's top-right.
 */
@Composable
fun Dock(
    current: Screen,
    isDefaultLauncher: Boolean,
    onHome: () -> Unit,
    onSearch: () -> Unit,
    onSearchAreas: () -> Unit,
    onNotifications: () -> Unit,
    onGym: () -> Unit,
    onRequestDefault: () -> Unit,
    modifier: Modifier = Modifier,
    frosted: Boolean = false,
    glass: GlassPane? = null,
) {
    val c = LocalTempoColors.current
    val s = LocalStrings.current
    val pillShape = RoundedCornerShape(percent = 50)
    val press = remember { Animatable(0f) }
    val body = if (glass != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val look = GlassLook(
            tint = c.bgSolid.copy(alpha = 0.55f),
            edge = c.accent.copy(alpha = 0.35f),
            corner = 32.dp,
            pressScale = PressScale,
            pressedCorner = 20.dp,
        )
        Modifier
            .glassPress(press)
            .glass(glass, look) { press.value }
            .graphicsLayer {
                val scale = 1f + (PressScale - 1f) * press.value.coerceAtLeast(0f)
                scaleX = scale
                scaleY = scale
            }
    } else {
        Modifier
            .clip(pillShape)
            .then(if (frosted) Modifier.wetPaper(c) else Modifier.background(c.card))
            .border(0.5.dp, c.accent.copy(alpha = if (frosted) 0.35f else 0.25f), pillShape)
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Floating capsule. Over Home it's a faint card pill on the wallpaper; over a sub-screen it
        // turns into a heavy translucent "wet wrinkled paper" panel so the list reads through it.
        // The 0.5dp border carries a hint of the accent. Long-pressing the pill requests the
        // default-home role (the old indicator bar carried this; it now lives on the capsule itself).
        Row(
            modifier = Modifier
                .padding(bottom = 12.dp)
                .then(body)
                .pointerInput(isDefaultLauncher) {
                    detectTapGestures(
                        onLongPress = { if (!isDefaultLauncher) onRequestDefault() },
                    )
                }
                .semantics {
                    if (!isDefaultLauncher) {
                        onLongClick(label = s.app.dockSetDefault) {
                            onRequestDefault()
                            true
                        }
                    }
                }
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockButton(TempoIcons.Home, active = current == Screen.Home, contentDescription = s.app.dockHome, onClick = onHome)
            DockButton(
                TempoIcons.Search,
                active = current == Screen.Search || current == Screen.Filter || current == Screen.SearchAreas,
                contentDescription = s.app.dockSearch,
                onClick = onSearch,
                onLongClick = onSearchAreas,
                onLongClickLabel = s.app.dockSearchAreas,
            )
            DockButton(TempoIcons.Bell, active = current == Screen.Notifications, contentDescription = s.app.dockNotifications, onClick = onNotifications)
            DockButton(TempoIcons.Dumbbell, active = current == Screen.Gym, contentDescription = s.app.dockGym, onClick = onGym)
        }
    }
}

private const val PressScale = 1.06f

/** How far a press gets before a release may spring it back, so a quick tap still shows. */
private const val PressReleaseThreshold = 0.75f

/**
 * The whole capsule gives under a finger, as one piece of glass. Watches the touch without consuming
 * it, so the tabs keep their taps. Does nothing when the user has system animations off.
 */
private fun Modifier.glassPress(press: Animatable<Float, AnimationVector1D>): Modifier = composed {
    var down by remember { mutableStateOf(false) }
    LaunchedEffect(press) {
        snapshotFlow { down }.drop(1).collectLatest { pressed ->
            if (!ValueAnimator.areAnimatorsEnabled()) return@collectLatest
            if (pressed) {
                this@LaunchedEffect.launch {
                    press.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
                }
            } else {
                snapshotFlow { press.value }.first { it > PressReleaseThreshold }
                press.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
            }
        }
    }
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            down = true
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                } while (event.changes.any { it.pressed })
            } finally {
                down = false
            }
        }
    }
}

/**
 * One dock tab.
 *
 * **No indication, and it must stay that way.** The dock is a floating capsule barely wider than its
 * four glyphs, so a press wash inside a tab would draw a tile *inside* the pill — a rectangle in a
 * capsule, which is the exact fault the house press indication was written to remove. The tint moving
 * to vermillion is the feedback, and it is the only one this control needs: every tab changes the
 * whole page under it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockButton(
    paths: List<String>,
    active: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
) {
    val c = LocalTempoColors.current
    val tint = if (active) c.accent else c.inkFaint
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            // 48dp meets the minimum accessible touch target while the glyph stays 23dp.
            .size(48.dp)
            .clip(TempoShapes.Glyph)
            .then(
                if (onLongClick != null) {
                    // Combined so this button consumes the long-press and the capsule's
                    // default-home long-press does not also fire.
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onLongClickLabel = onLongClickLabel,
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                    )
                },
            )
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        LineIcon(paths = paths, color = tint, size = 23.dp)
    }
}
