package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.lifeofaitor.kitapagon.core.packagedownload.InstalledWikipediaPackage
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishSizeOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/**
 * Before a download: its size, where to keep it with the free room of each place, and whether the mobile data may be
 * used (decision 0022). It cannot start where it does not fit.
 */
@Composable
internal fun DownloadDialog(
    choice: DownloadChoice,
    volumes: List<VolumeSpace>,
    viewModel: WikipediaPackagesViewModel,
) {
    val fits = choice.fitsIn(volumes)
    AlertDialog(
        onDismissRequest = viewModel::dismissDialogs,
        title = { Text(stringResource(R.string.wikipedia_download_title, choice.collection.title)) },
        text = { DownloadDetails(choice, volumes, fits, viewModel) },
        confirmButton = {
            TextButton(onClick = viewModel::startDownload, enabled = fits) {
                Text(stringResource(R.string.wikipedia_package_download))
            }
        },
        dismissButton = {
            TextButton(onClick = viewModel::dismissDialogs) { Text(stringResource(R.string.wikipedia_dialog_cancel)) }
        },
    )
}

@Composable
private fun DownloadDetails(
    choice: DownloadChoice,
    volumes: List<VolumeSpace>,
    fits: Boolean,
    viewModel: WikipediaPackagesViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Text(descriptionOf(choice.collection))
        if (volumes.size > 1) Places(choice, volumes, viewModel::chooseVolume)
        CheckedLine(
            stringResource(R.string.wikipedia_download_mobile_data),
            choice.mobileDataAllowed,
            viewModel::allowMobileData,
        )
        Text(stringResource(R.string.wikipedia_download_wifi_only))
        if (!fits) Text(stringResource(R.string.wikipedia_download_no_room), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun Places(
    choice: DownloadChoice,
    volumes: List<VolumeSpace>,
    onChoose: (String) -> Unit,
) {
    Text(stringResource(R.string.wikipedia_download_where), style = MaterialTheme.typography.titleSmall)
    volumes.forEach { volume ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TouchTargets.minimum)
                    .selectable(
                        selected = volume.id == choice.volumeId,
                        role = Role.RadioButton,
                    ) { onChoose(volume.id) },
        ) {
            RadioButton(selected = volume.id == choice.volumeId, onClick = null)
            Text(
                stringResource(R.string.wikipedia_download_volume, placeOf(volume.id), spanishSizeOf(volume.freeBytes)),
            )
        }
    }
}

@Composable
private fun CheckedLine(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TouchTargets.minimum)
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label)
    }
}

@Composable
internal fun DeleteDialog(
    installed: InstalledWikipediaPackage,
    viewModel: WikipediaPackagesViewModel,
) {
    val collection = installed.collection
    AlertDialog(
        onDismissRequest = viewModel::dismissDialogs,
        title = { Text(stringResource(R.string.wikipedia_delete_title, collection.title)) },
        text = {
            Text(
                stringResource(
                    R.string.wikipedia_delete_text,
                    flavourOf(collection),
                    spanishSizeOf(collection.file.sizeBytes),
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = viewModel::confirmDeletion) { Text(stringResource(R.string.wikipedia_package_delete)) }
        },
        dismissButton = {
            TextButton(onClick = viewModel::dismissDialogs) { Text(stringResource(R.string.wikipedia_dialog_cancel)) }
        },
    )
}
