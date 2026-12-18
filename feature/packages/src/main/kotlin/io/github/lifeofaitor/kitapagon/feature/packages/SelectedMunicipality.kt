package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.language.readableSizeOf
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityMatch
import io.github.lifeofaitor.kitapagon.core.ui.component.PrimaryButton
import io.github.lifeofaitor.kitapagon.core.ui.component.SecondaryButton

/** What the screen shows once a municipality is chosen: its size, then its download and its problems. */
@Composable
internal fun SelectionContent(
    selection: Selection,
    actions: ChooseMunicipalityActions,
) {
    val name = selection.match.municipality.names.official
    Text(
        stringResource(R.string.choose_municipality_and_province, name, selection.match.provinceName),
        style = MaterialTheme.typography.titleLarge,
    )
    when (selection) {
        is Selection.LoadingDetails -> Waiting(stringResource(R.string.choose_loading_details, name))
        is Selection.DetailsUnavailable -> DetailsUnavailable(selection.match, actions)
        is Selection.ReadyToDownload -> ReadyToDownload(selection, actions)
        is Selection.Downloading -> Downloading(selection.download, actions)
    }
}

@Composable
private fun DetailsUnavailable(
    match: MunicipalityMatch,
    actions: ChooseMunicipalityActions,
) {
    Text(stringResource(R.string.choose_details_failed, match.municipality.names.official))
    ActionButtons(
        primary = stringResource(R.string.choose_retry) to { actions.onChoose(match) },
        secondary = stringResource(R.string.choose_other_municipality) to actions.onChooseAnother,
    )
}

@Composable
private fun ReadyToDownload(
    selection: Selection.ReadyToDownload,
    actions: ChooseMunicipalityActions,
) {
    Text(stringResource(R.string.choose_download_size, readableSizeOf(selection.target.totalBytes)))
    Text(stringResource(R.string.choose_privacy), style = MaterialTheme.typography.bodyMedium)
    ActionButtons(
        primary = stringResource(R.string.choose_download) to actions.onDownload,
        secondary = stringResource(R.string.choose_other_municipality) to actions.onChooseAnother,
    )
}

@Composable
private fun Downloading(
    download: DownloadState,
    actions: ChooseMunicipalityActions,
) {
    when (download) {
        DownloadState.Waiting -> InProgress(stringResource(R.string.choose_waiting), null, actions)
        is DownloadState.Running -> Running(download, actions)
        DownloadState.Installed -> Text(stringResource(R.string.choose_installed))
        is DownloadState.Failed -> Retry(failureText(download), actions)
        DownloadState.Cancelled -> Retry(stringResource(R.string.choose_cancelled), actions)
    }
}

@Composable
private fun Running(
    running: DownloadState.Running,
    actions: ChooseMunicipalityActions,
) {
    val progress = running.progress
    val text =
        if (progress == null) {
            stringResource(R.string.choose_downloading_starting)
        } else {
            stringResource(
                R.string.choose_downloading,
                readableSizeOf(progress.downloadedBytes),
                readableSizeOf(progress.totalBytes),
            )
        }
    InProgress(text, progress?.let { it.downloadedBytes.toFloat() / it.totalBytes }, actions)
}

@Composable
private fun InProgress(
    text: String,
    fraction: Float?,
    actions: ChooseMunicipalityActions,
) {
    Text(text)
    if (fraction == null) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    } else {
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
    }
    SecondaryButton(stringResource(R.string.choose_cancel_download), actions.onCancelDownload)
}

@Composable
private fun Retry(
    text: String,
    actions: ChooseMunicipalityActions,
) {
    Text(text, color = MaterialTheme.colorScheme.error)
    ActionButtons(
        primary = stringResource(R.string.choose_try_again) to actions.onDownload,
        secondary = stringResource(R.string.choose_other_municipality) to actions.onChooseAnother,
    )
}

@Composable
private fun ActionButtons(
    primary: Pair<String, () -> Unit>,
    secondary: Pair<String, () -> Unit>,
) {
    PrimaryButton(primary.first, primary.second, Modifier.fillMaxWidth())
    SecondaryButton(secondary.first, secondary.second, Modifier.fillMaxWidth())
}
