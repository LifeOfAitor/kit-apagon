package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishSizeOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

// One package in the list: what it is, and what can be done with it now.

@Composable
internal fun DownloadStatus(
    collection: KiwixCollection,
    isInstalled: Boolean,
    download: PackageDownloadState?,
    viewModel: WikipediaPackagesViewModel,
) {
    when {
        isInstalled -> {
            Text(stringResource(R.string.wikipedia_package_downloaded))
        }

        download is PackageDownloadState.Running -> {
            Ongoing(runningText(download)) { viewModel.cancel(collection) }
        }

        download == PackageDownloadState.Waiting -> {
            Ongoing(stringResource(R.string.wikipedia_package_waiting)) {
                viewModel.cancel(collection)
            }
        }

        download is PackageDownloadState.Failed -> {
            Retry(problemOf(download.problem)) { viewModel.choose(collection) }
        }

        else -> {
            PackageButton(stringResource(R.string.wikipedia_package_download)) { viewModel.choose(collection) }
        }
    }
}

@Composable
private fun runningText(download: PackageDownloadState.Running): String =
    stringResource(
        R.string.wikipedia_package_running,
        (download.receivedBytes * FULL_PERCENT / download.totalBytes.coerceAtLeast(1)).toInt(),
        spanishSizeOf(download.totalBytes),
    )

@Composable
private fun Ongoing(
    text: String,
    onCancel: () -> Unit,
) {
    Text(text)
    PackageButton(stringResource(R.string.wikipedia_package_cancel), onCancel)
}

@Composable
internal fun Retry(
    problem: String,
    onRetry: () -> Unit,
) {
    Text(problem, color = MaterialTheme.colorScheme.error)
    PackageButton(stringResource(R.string.wikipedia_packages_retry), onRetry)
}

@Composable
internal fun PackageLine(
    title: String?,
    description: String,
    actions: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        title?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
        Text(description)
        actions()
    }
}

@Composable
private fun PackageButton(
    label: String,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick = onClick, modifier = Modifier.heightIn(min = TouchTargets.minimum)) { Text(label) }
}

private const val FULL_PERCENT = 100
