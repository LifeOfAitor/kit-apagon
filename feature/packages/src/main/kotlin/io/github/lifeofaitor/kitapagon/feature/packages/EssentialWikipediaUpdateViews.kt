package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishLongDateOf
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishSizeOf

/** Whether the essential Wikipedia of the phone is the newest, or the offer of a newer one and its download. */
@Composable
internal fun EssentialWikipediaRow(
    status: EssentialWikipediaStatus,
    onUpdate: () -> Unit,
) {
    when (status) {
        EssentialWikipediaStatus.NotCompared -> Unit
        is EssentialWikipediaStatus.UpToDate -> Text(upToDateText(status))
        is EssentialWikipediaStatus.Newer -> NewerEssentialWikipedia(status, onUpdate)
    }
}

@Composable
private fun upToDateText(upToDate: EssentialWikipediaStatus.UpToDate): String =
    upToDate.generatedOn?.let { generatedOn ->
        stringResource(R.string.essential_wikipedia_up_to_date, spanishLongDateOf(generatedOn) ?: generatedOn)
    } ?: stringResource(R.string.essential_wikipedia_up_to_date_undated)

@Composable
private fun NewerEssentialWikipedia(
    newer: EssentialWikipediaStatus.Newer,
    onUpdate: () -> Unit,
) {
    val date = spanishLongDateOf(newer.essential.generatedOn) ?: newer.essential.generatedOn
    when (val download = newer.download) {
        null -> {
            val size = spanishSizeOf(newer.essential.file.sizeBytes)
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
