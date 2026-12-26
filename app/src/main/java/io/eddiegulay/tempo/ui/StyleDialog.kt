package io.eddiegulay.tempo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

/** Choose what the page is made of. Light or dark stays with the sun/moon toggle beside it. */
@Composable
fun StyleDialog(
    current: TempoStyle,
    onChoose: (TempoStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalTempoColors.current
    val s = LocalStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.bgSolid,
        shape = TempoShapes.Sheet,
        text = {
            Column {
                ChoiceRow(
                    name = s.search.styleWashi,
                    selected = current == TempoStyle.Washi,
                    onClick = { onChoose(TempoStyle.Washi) },
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hair))
                ChoiceRow(
                    name = s.search.styleGlass,
                    selected = current == TempoStyle.MaterialGlass,
                    onClick = { onChoose(TempoStyle.MaterialGlass) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = s.dialog.dismiss,
                    style = TextStyle(fontFamily = Mincho, fontSize = 13.sp, color = c.inkFaint),
                )
            }
        },
    )
}
