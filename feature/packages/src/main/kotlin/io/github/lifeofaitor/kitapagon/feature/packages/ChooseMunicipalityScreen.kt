package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityMatch
import io.github.lifeofaitor.kitapagon.core.packageformat.PackageId
import io.github.lifeofaitor.kitapagon.core.ui.component.NavigationRow
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

@Composable
fun ChooseMunicipalityScreen(
    viewModel: ChooseMunicipalityViewModel,
    onInstalled: (PackageId) -> Unit,
    networkAccess: NetworkAccess,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isNetworkBlocked by networkAccess.isBlocked.collectAsStateWithLifecycle(initialValue = false)
    val downloading = state.selection as? Selection.Downloading
    val installedId =
        downloading
            ?.target
            ?.info
            ?.id
            ?.takeIf { downloading.download == DownloadState.Installed }
    LaunchedEffect(installedId) { installedId?.let(onInstalled) }
    ChooseMunicipalityContent(state, ChooseMunicipalityActions.of(viewModel), modifier, isNetworkBlocked)
}

/** Everything the person can do on the screen. */
internal data class ChooseMunicipalityActions(
    val onRetryList: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val onChoose: (MunicipalityMatch) -> Unit,
    val onChooseAnother: () -> Unit,
    val onDownload: () -> Unit,
    val onCancelDownload: () -> Unit,
) {
    companion object {
        fun of(viewModel: ChooseMunicipalityViewModel) =
            ChooseMunicipalityActions(
                onRetryList = viewModel::loadList,
                onQueryChange = viewModel::search,
                onChoose = viewModel::choose,
                onChooseAnother = viewModel::chooseAnother,
                onDownload = viewModel::download,
                onCancelDownload = viewModel::cancelDownload,
            )
    }
}

/**
 * One list that scrolls as a whole, so that sideways, with large text or with the keyboard open nothing is squeezed:
 * the title and the warnings scroll away, and the search field stays at the top.
 */
@Composable
internal fun ChooseMunicipalityContent(
    state: ChooseMunicipalityState,
    actions: ChooseMunicipalityActions,
    modifier: Modifier = Modifier,
    isNetworkBlocked: Boolean = false,
) {
    val selection = state.selection
    // While a download runs, back leaves the screen and the download goes on in the background.
    BackHandler(enabled = selection != null && !selection.isDownloadInProgress()) { actions.onChooseAnother() }
    Surface(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            item { Text(stringResource(R.string.choose_title), style = MaterialTheme.typography.headlineSmall) }
            if (isNetworkBlocked) item { NetworkBlockedWarning() }
            when (val list = state.list) {
                ListState.Loading -> part { Waiting(stringResource(R.string.choose_loading_list)) }
                is ListState.Unavailable -> part { Problem(listProblemText(list.problem), actions.onRetryList) }
                is ListState.Ready -> searchOrSelection(state.query, state.matches, selection, actions)
            }
        }
    }
}

// The items of a list lay their contents one over another, so a part made of several goes in a column.
private fun LazyListScope.part(content: @Composable ColumnScope.() -> Unit) {
    item { Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium), content = content) }
}

private fun LazyListScope.searchOrSelection(
    query: String,
    matches: List<MunicipalityMatch>,
    selection: Selection?,
    actions: ChooseMunicipalityActions,
) {
    if (selection == null) {
        search(query, matches, actions)
    } else {
        part { SelectionContent(selection, actions) }
    }
}

private fun LazyListScope.search(
    query: String,
    matches: List<MunicipalityMatch>,
    actions: ChooseMunicipalityActions,
) {
    // The matches scroll under the field, so it needs the background of the screen.
    stickyHeader(key = SEARCH_FIELD_KEY) {
        OutlinedTextField(
            value = query,
            onValueChange = actions.onQueryChange,
            label = { Text(stringResource(R.string.choose_search_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface),
        )
    }
    when {
        query.isBlank() -> item { Text(stringResource(R.string.choose_type_to_search)) }
        matches.isEmpty() -> item { Text(stringResource(R.string.choose_no_matches)) }
        else -> matches(matches, actions.onChoose)
    }
}

private fun LazyListScope.matches(
    matches: List<MunicipalityMatch>,
    onChoose: (MunicipalityMatch) -> Unit,
) {
    items(matches, key = { it.municipality.id.value }) { match ->
        NavigationRow(
            match.municipality.names.official,
            onClick = { onChoose(match) },
            summary = match.provinceName,
        )
    }
}

private const val SEARCH_FIELD_KEY = "search field"

private fun Selection.isDownloadInProgress(): Boolean =
    this is Selection.Downloading && (download == DownloadState.Waiting || download is DownloadState.Running)
