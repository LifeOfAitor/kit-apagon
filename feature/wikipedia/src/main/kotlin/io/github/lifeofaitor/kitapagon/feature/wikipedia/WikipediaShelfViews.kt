package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/** The name of a Wikipedia of the shelf, such as "Wikipedia esencial" or "Medicina, sin imágenes". */
@Composable
internal fun nameOf(kind: WikipediaKind): String =
    when (kind) {
        WikipediaKind.Essential -> {
            stringResource(R.string.wikipedia_title)
        }

        is WikipediaKind.Package -> {
            stringResource(
                R.string.wikipedia_package_name,
                kind.collection.title,
                flavourOf(kind.collection).lowercase(),
            )
        }
    }

/** Which Wikipedia is being read and, when the phone has more than one, the way to read another. */
@Composable
internal fun ShelfChoice(
    shelf: List<WikipediaKind>,
    reading: Int,
    onRead: (Int) -> Unit,
) {
    if (shelf.size < 2) return
    var choosing by remember { mutableStateOf(false) }
    Text(stringResource(R.string.wikipedia_reading, nameOf(shelf[reading])))
    OutlinedButton(onClick = { choosing = true }, modifier = Modifier.heightIn(min = TouchTargets.minimum)) {
        Text(stringResource(R.string.wikipedia_read_other))
    }
    if (choosing) {
        ShelfDialog(shelf, reading, onDismiss = { choosing = false }) { position ->
            choosing = false
            onRead(position)
        }
    }
}

@Composable
private fun ShelfDialog(
    shelf: List<WikipediaKind>,
    reading: Int,
    onDismiss: () -> Unit,
    onChoose: (Int) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.wikipedia_read_which)) },
        text = {
            Column {
                shelf.forEachIndexed { position, kind ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = TouchTargets.minimum)
                                .selectable(
                                    selected = position == reading,
                                    role = Role.RadioButton,
                                ) { onChoose(position) },
                    ) {
                        RadioButton(selected = position == reading, onClick = null)
                        Text(nameOf(kind))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.wikipedia_dialog_cancel)) } },
    )
}
