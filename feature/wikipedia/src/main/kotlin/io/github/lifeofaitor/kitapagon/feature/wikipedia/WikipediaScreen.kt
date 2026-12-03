package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishLongDateOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets
import kotlinx.coroutines.launch

/**
 * The Wikipedia of the app (decision 0022): a search by title and the article, always under the notice that it is
 * not an official source.
 */
@Composable
fun WikipediaScreen(
    viewModel: WikipediaViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbars = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val externalLinkMessage = stringResource(R.string.wikipedia_external_link)
    Scaffold(modifier = modifier.fillMaxSize(), snackbarHost = { SnackbarHost(snackbars) }) { padding ->
        Column(
            modifier = Modifier.padding(padding).safeDrawingPadding().padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            NotOfficialNotice()
            WikipediaBody(state, viewModel) { scope.launch { snackbars.showSnackbar(externalLinkMessage) } }
        }
    }
}

@Composable
private fun WikipediaBody(
    state: WikipediaState,
    viewModel: WikipediaViewModel,
    onExternalLink: () -> Unit,
) {
    val archive = state.archive
    val content = viewModel.content
    val openArticle = state.openArticle
    when {
        archive is ArchiveState.Ready && content != null && openArticle != null -> {
            Article(content, openArticle, onExternalLink, onClose = viewModel::closeArticle)
        }

        archive is ArchiveState.Ready -> {
            Search(archive, state, onSearch = viewModel::search, onOpen = viewModel::open)
        }

        archive is ArchiveState.Unavailable -> {
            Text(stringResource(R.string.wikipedia_unavailable), color = MaterialTheme.colorScheme.error)
        }

        else -> {
            Text(stringResource(R.string.wikipedia_opening))
        }
    }
}

@Composable
private fun Article(
    content: WikipediaContent,
    path: String,
    onExternalLink: () -> Unit,
    onClose: () -> Unit,
) {
    OutlinedButton(onClick = onClose, modifier = Modifier.heightIn(min = TouchTargets.minimum)) {
        Text(stringResource(R.string.wikipedia_back_to_search))
    }
    ArticleView(content, path, onExternalLink, onClose, modifier = Modifier.fillMaxSize())
}

@Composable
private fun NotOfficialNotice() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Text(
            text = stringResource(R.string.wikipedia_not_official),
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(Spacing.medium),
        )
    }
}

@Composable
private fun Search(
    archive: ArchiveState.Ready,
    state: WikipediaState,
    onSearch: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    OutlinedTextField(
        value = state.query,
        onValueChange = onSearch,
        label = { Text(stringResource(R.string.wikipedia_search_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = Modifier.fillMaxWidth(),
    )
    LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        when {
            state.query.isBlank() -> {
                item { StartingPoint(archive, onOpen) }
            }

            state.results.isEmpty() -> {
                item { Text(stringResource(R.string.wikipedia_no_results)) }
            }

            else -> {
                items(
                    state.results,
                    key = { it.path },
                ) { article -> ArticleButton(article.title) { onOpen(article.path) } }
            }
        }
    }
}

@Composable
private fun StartingPoint(
    archive: ArchiveState.Ready,
    onOpen: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        Text(
            stringResource(R.string.wikipedia_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.wikipedia_explanation))
        archive.generatedOn?.let(::spanishLongDateOf)?.let { date ->
            Text(stringResource(R.string.wikipedia_generated_on, date))
        }
        archive.mainPage?.let { main ->
            ArticleButton(stringResource(R.string.wikipedia_open_main_page, main.title)) { onOpen(main.path) }
        }
    }
}

@Composable
private fun ArticleButton(
    label: String,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TouchTargets.minimum),
    ) { Text(label, modifier = Modifier.fillMaxWidth()) }
}
