package io.eddiegulay.tempo.ui.glass

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.foundation.border
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import io.eddiegulay.tempo.ui.theme.LocalTempoColors
import io.eddiegulay.tempo.ui.theme.TempoShapes
import java.util.function.Consumer

/**
 * Every dialog in Tempo. A dialog is its own window, so in Material Glass the frost is Android's blur
 * behind the window rather than our shader. Where the system has that off, or before Android 12, the
 * panel is solid.
 */
@Composable
fun TempoDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
) {
    val c = LocalTempoColors.current
    val frosted = c.overWallpaper && windowBlurEnabled()
    val rim = if (c.overWallpaper) {
        Modifier.border(
            1.dp,
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (c.isDark) 0.34f else 0.95f),
                0.25f to c.hair,
                1f to c.hair,
            ),
            TempoShapes.Sheet,
        )
    } else {
        Modifier
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = rim,
        containerColor = if (frosted) c.bgSolid.copy(alpha = 0.66f) else c.bgSolid,
        shape = TempoShapes.Sheet,
        title = title,
        text = text,
        confirmButton = {
            if (frosted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) BlurBehindWindow()
            confirmButton()
        },
        dismissButton = dismissButton,
    )
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun BlurBehindWindow() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val radius = with(LocalDensity.current) { 24.dp.roundToPx() }
    SideEffect {
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.attributes = window.attributes.apply { blurBehindRadius = radius }
        window.setDimAmount(0.28f)
    }
}

/** Battery saver and some phones turn window blur off, and it can change while a dialog is open. */
@Composable
private fun windowBlurEnabled(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.WINDOW_SERVICE) as WindowManager }
    var enabled by remember(manager) { mutableStateOf(manager.isCrossWindowBlurEnabled) }
    DisposableEffect(manager) {
        val listener = Consumer<Boolean> { enabled = it }
        manager.addCrossWindowBlurEnabledListener(listener)
        onDispose { manager.removeCrossWindowBlurEnabledListener(listener) }
    }
    return enabled
}
