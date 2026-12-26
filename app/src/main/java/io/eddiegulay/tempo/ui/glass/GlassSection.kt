package io.eddiegulay.tempo.ui.glass

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.eddiegulay.tempo.ui.theme.LocalTempoColors

/** Groups content that lies bare on the paper in Washi onto one panel in Material Glass. */
@Composable
fun GlassSection(gap: Dp = 0.dp, inset: Dp = 6.dp, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalTempoColors.current
    val panel = if (c.overWallpaper) {
        Modifier.padding(vertical = gap).glassPanel(c).padding(horizontal = 14.dp, vertical = inset)
    } else {
        Modifier
    }
    Column(Modifier.fillMaxWidth().then(panel), content = content)
}
