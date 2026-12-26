package io.eddiegulay.tempo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.eddiegulay.tempo.data.TempoStyle
import io.eddiegulay.tempo.i18n.LocalStrings
import io.eddiegulay.tempo.ui.theme.LocalTempoColors
import io.eddiegulay.tempo.ui.theme.Mincho
import io.eddiegulay.tempo.ui.theme.TempoShapes

/** What the page is made of, and whether it is light or dark. Stays open so both can be tried. */
@Composable
fun AppearanceDialog(
    style: TempoStyle,
    isDark: Boolean,
    onChooseStyle: (TempoStyle) -> Unit,
    onChooseDark: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalTempoColors.current
    val s = LocalStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.bgSolid,
        shape = TempoShapes.Sheet,
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ChoiceRow(s.search.styleWashi, style == TempoStyle.Washi) { onChooseStyle(TempoStyle.Washi) }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hair))
                ChoiceRow(s.search.styleGlass, style == TempoStyle.MaterialGlass) {
                    onChooseStyle(TempoStyle.MaterialGlass)
                }
                Spacer(Modifier.height(24.dp))
                ChoiceRow(s.search.light, !isDark) { onChooseDark(false) }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hair))
                ChoiceRow(s.search.dark, isDark) { onChooseDark(true) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = s.search.close,
                    style = TextStyle(fontFamily = Mincho, fontSize = 13.sp, color = c.inkFaint),
                )
            }
        },
    )
}
