package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishLongDateOf
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishSizeOf

/** The offer of a newer essential Wikipedia, or how its download is going. */
@Composable
internal fun EssentialWikipediaUpdateRow(
    update: EssentialWikipediaUpdate,
    onUpdate: () -> Unit,
) {
    val date = spanishLongDateOf(update.essential.generatedOn) ?: update.essential.generatedOn
    when (val download = update.download) {
        null -> {
            val size = spanishSizeOf(update.essential.file.sizeBytes)
            UpdateOffer(stringResource(R.string.essential_wikipedia_newer_available, date, size), onUpdate)
        }

        DownloadState.Waiting -> {
            Text(stringResource(R.string.essential_wikipedia_waiting))
        }

        is DownloadState.Running -> {
            Text(runningText(download))
        }

        DownloadState.Installed -> {
            Text(stringResource(R.string.essential_wikipedia_installed, date))
        }

        is DownloadState.Failed -> {
            UpdateOffer(essentialWikipediaFailureText(download), onUpdate)
        }

        DownloadState.Cancelled -> {
            UpdateOffer(stringResource(R.string.choose_cancelled), onUpdate)
        }
    }
}

// Lost connections and the lack of room are said as for a map; the rest names the Wikipedia.
@Composable
private fun essentialWikipediaFailureText(failed: DownloadState.Failed): String =
    when (failed.problem) {
        DownloadProblem.SERVER -> stringResource(R.string.essential_wikipedia_failed_server)
        DownloadProblem.DAMAGED -> stringResource(R.string.essential_wikipedia_failed_damaged)
        DownloadProblem.STORAGE -> stringResource(R.string.essential_wikipedia_failed_storage)
        DownloadProblem.NO_CONNECTION, DownloadProblem.NOT_ENOUGH_SPACE -> failureText(failed)
    }
