package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lifeofaitor.kitapagon.core.ui.component.Notice
import io.github.lifeofaitor.kitapagon.core.ui.component.NoticeKind
import io.github.lifeofaitor.kitapagon.core.ui.component.PanelList
import io.github.lifeofaitor.kitapagon.core.ui.component.SecondaryButton
import io.github.lifeofaitor.kitapagon.core.ui.component.centredPanel
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import kotlinx.coroutines.launch

/**
 * The essential Wikipedia of the app (decisions 0022 and 0023): a search by title and the article, always with the
 * notice that it is not an official source.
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
    // The column below keeps clear of the bars and the keyboard by itself; the scaffold adding the bars again left an
    // empty band at the top. So the notices have to keep clear of them too.
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            val bottomAndSides = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            SnackbarHost(snackbars, Modifier.windowInsetsPadding(bottomAndSides))
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Box(modifier = Modifier.padding(padding).safeDrawingPadding()) {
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
    val openArticle = state.openArticle
    when {
        archive is ArchiveState.Ready && openArticle != null -> {
            val backLabel = backLabelOf(state, archive.index)
            Article(archive.content, openArticle, backLabel, onExternalLink, onClose = viewModel::closeArticle)
        }

        archive is ArchiveState.Ready -> {
            Search(archive, state, viewModel)
        }

        archive is ArchiveState.Unavailable -> {
            BelowTheNotice {
                Text(stringResource(R.string.wikipedia_unavailable), color = MaterialTheme.colorScheme.error)
            }
        }

        else -> {
            BelowTheNotice { Text(stringResource(R.string.wikipedia_opening)) }
        }
    }
}

// What is not a list: an article, or why there is none yet.
@Composable
private fun BelowTheNotice(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.centredPanel().padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        NotOfficialNotice()
        content()
    }
}

@Composable
private fun Article(
    content: WikipediaContent,
    path: String,
    backLabel: String,
    onExternalLink: () -> Unit,
    onClose: () -> Unit,
) {
    BoxWithConstraints {
        if (maxHeight < LOW_SCREEN_HEIGHT && maxWidth > maxHeight) {
            Row(
                modifier = Modifier.fillMaxSize().padding(Spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            ) {
                BesideTheArticle(backLabel, onClose, Modifier.weight(SIDE_SHARE))
                ArticleView(content, path, onExternalLink, onClose, Modifier.weight(1 - SIDE_SHARE).fillMaxHeight())
            }
        } else {
            BelowTheNotice {
                SecondaryButton(backLabel, onClose)
                ArticleView(content, path, onExternalLink, onClose, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

// On a low screen, such as that of a phone sideways, what goes above the article goes beside it: with large text it
// left the article a single line. The button goes first, so it is always in sight.
@Composable
private fun BesideTheArticle(
    backLabel: String,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        SecondaryButton(backLabel, onClose)
        NotOfficialNotice()
    }
}

// Closing the article goes back to the search when something is written, and otherwise to the page of the index.
@Composable
private fun backLabelOf(
    state: WikipediaState,
    index: ArticleIndex,
): String {
    val page = state.indexPage
    val topic = (page as? IndexPage.Topic)?.let { index.topics.getOrNull(it.position) }
    return when {
        state.query.isNotBlank() || page == null -> stringResource(R.string.wikipedia_back_to_search)
        topic != null -> stringResource(R.string.wikipedia_back_to_topic, topic.name)
        else -> stringResource(R.string.wikipedia_back_to_all_articles)
    }
}

// Amber, the colour of the warnings: the red stays for the 112.
@Composable
private fun NotOfficialNotice() {
    Notice(stringResource(R.string.wikipedia_not_official), NoticeKind.WARNING)
}

@Composable
private fun Search(
    archive: ArchiveState.Ready,
    state: WikipediaState,
    viewModel: WikipediaViewModel,
) {
    val page = state.indexPage
    BackHandler(enabled = page != null) { viewModel.closeIndexPage() }
    // Each page of the index opens at its beginning, not where the previous one was scrolled to. One list that
    // scrolls as a whole, so that sideways with the keyboard open the notice scrolls away instead of squeezing the
    // field, which stays at the top.
    key(page) {
        PanelList(spacing = Spacing.small) {
            item { NotOfficialNotice() }
            stickyHeader(key = SEARCH_FIELD_KEY) { SearchField(state.query, viewModel::search) }
            when {
                state.query.isNotBlank() -> results(state.results, viewModel::open)
                page != null -> indexPage(archive.index, page, viewModel)
                else -> start(archive, viewModel)
            }
        }
    }
}

// The list scrolls under the field, so it needs the background of the screen.
@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text(stringResource(R.string.wikipedia_search_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background),
    )
}

private const val SEARCH_FIELD_KEY = "search field"

// Android calls a screen below this height compact: that of nearly every phone sideways.
private val LOW_SCREEN_HEIGHT = 480.dp

// The part of the width for the notice and the button beside the article.
private const val SIDE_SHARE = 0.4f
