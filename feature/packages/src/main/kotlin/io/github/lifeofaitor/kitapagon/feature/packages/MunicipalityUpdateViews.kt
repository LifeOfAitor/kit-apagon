package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishLongDateOf
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishSizeOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/** The button that looks for newer data, and what it found for [municipalities]. */
@Composable
internal fun UpdatesHeader(
    updates: UpdatesState,
    municipalities: List<InstalledMunicipality>,
    onCheckForUpdates: () -> Unit,
) {
    val check = updates.check
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Button(
            onClick = onCheckForUpdates,
            enabled = check != UpdateCheck.Checking,
            modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum),
        ) { Text(stringResource(R.string.updates_check)) }
        checkMessage(updates, municipalities)?.let { Text(it) }
    }
}

// Without municipalities the search is only for the essential Wikipedia, which says how it is by itself.
@Composable
private fun checkMessage(
    updates: UpdatesState,
    municipalities: List<InstalledMunicipality>,
): String? =
    when (val check = updates.check) {
        UpdateCheck.NotChecked -> {
            null
        }

        UpdateCheck.Checking -> {
            stringResource(R.string.updates_checking)
        }

        is UpdateCheck.Failed -> {
            listProblemText(check.problem)
        }

        is UpdateCheck.Checked -> {
            municipalities.ifEmpty { null }?.let { checkedText(check, it.any(updates::hasNewerDataFor)) }
        }
    }

@Composable
private fun checkedText(
    check: UpdateCheck.Checked,
    isAnyMunicipalityOutdated: Boolean,
): String {
    val date = spanishLongDateOf(check.list.dataVersion) ?: check.list.dataVersion
    return if (isAnyMunicipalityOutdated) {
        stringResource(R.string.updates_newer_available, date)
    } else {
        stringResource(R.string.updates_municipalities_up_to_date, date)
    }
}

/** For one municipality: the offer to update it, or how its update is going. */
@Composable
internal fun MunicipalityUpdateRow(
    municipality: InstalledMunicipality,
    updates: UpdatesState,
    onUpdate: (InstalledMunicipality) -> Unit,
) {
    when (val update = updates.updates[municipality.id]) {
        MunicipalityUpdate.Preparing -> {
            Text(stringResource(R.string.updates_preparing))
        }

        MunicipalityUpdate.Unavailable -> {
            UpdateOffer(stringResource(R.string.updates_unavailable)) {
                onUpdate(municipality)
            }
        }

        is MunicipalityUpdate.Downloading -> {
            UpdateDownload(update.download) { onUpdate(municipality) }
        }

        null -> {
            if (updates.hasNewerDataFor(
                    municipality,
                )
            ) {
                UpdateOffer(stringResource(R.string.updates_municipality_has_newer_data)) {
                    onUpdate(municipality)
                }
            }
        }
    }
}

@Composable
private fun UpdateDownload(
    download: DownloadState,
    onRetry: () -> Unit,
) {
    when (download) {
        DownloadState.Waiting -> Text(stringResource(R.string.choose_waiting))
        is DownloadState.Running -> Text(runningText(download))
        DownloadState.Installed -> Text(stringResource(R.string.choose_installed))
        is DownloadState.Failed -> UpdateOffer(failureText(download), onRetry)
        DownloadState.Cancelled -> UpdateOffer(stringResource(R.string.choose_cancelled), onRetry)
    }
}

@Composable
internal fun runningText(running: DownloadState.Running): String =
    running.progress?.let {
        stringResource(R.string.choose_downloading, spanishSizeOf(it.downloadedBytes), spanishSizeOf(it.totalBytes))
    }
        ?: stringResource(R.string.choose_downloading_starting)

@Composable
internal fun UpdateOffer(
    text: String,
    onUpdate: () -> Unit,
) {
    Text(text, color = MaterialTheme.colorScheme.primary)
    OutlinedButton(onClick = onUpdate, modifier = Modifier.heightIn(min = TouchTargets.minimum)) {
        Text(stringResource(R.string.updates_update))
    }
}
