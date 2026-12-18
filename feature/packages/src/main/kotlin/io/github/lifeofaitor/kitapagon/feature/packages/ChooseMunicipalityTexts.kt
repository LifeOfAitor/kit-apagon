package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.language.readableSizeOf
import io.github.lifeofaitor.kitapagon.core.ui.component.PrimaryButton

@Composable
internal fun Waiting(text: String) {
    CircularProgressIndicator()
    Text(text)
}

@Composable
internal fun Problem(
    text: String,
    onRetry: () -> Unit,
) {
    Text(text)
    PrimaryButton(stringResource(R.string.choose_retry), onRetry)
}

@Composable
internal fun listProblemText(problem: ListProblem): String =
    when (problem) {
        ListProblem.NO_CONNECTION -> stringResource(R.string.choose_list_no_connection)
        ListProblem.SERVER -> stringResource(R.string.choose_list_server)
        ListProblem.NOT_SIGNED -> stringResource(R.string.choose_list_not_signed)
        ListProblem.APP_OUTDATED -> stringResource(R.string.choose_list_app_outdated)
    }

@Composable
internal fun failureText(failed: DownloadState.Failed): String =
    when (failed.problem) {
        DownloadProblem.NO_CONNECTION -> {
            stringResource(R.string.choose_failed_no_connection)
        }

        DownloadProblem.SERVER -> {
            stringResource(R.string.choose_failed_server)
        }

        DownloadProblem.DAMAGED -> {
            stringResource(R.string.choose_failed_damaged)
        }

        DownloadProblem.STORAGE -> {
            stringResource(R.string.choose_failed_storage)
        }

        DownloadProblem.NOT_ENOUGH_SPACE -> {
            stringResource(R.string.choose_failed_not_enough_space, readableSizeOf(failed.neededBytes ?: 0))
        }
    }
