package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishLongDateOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

// The lists of the screen: the results of a search, and the index by topic and from A to Z.

internal fun LazyListScope.results(
    results: List<ArticleTitle>,
    onOpen: (String) -> Unit,
) {
    if (results.isEmpty()) {
        item { Text(stringResource(R.string.wikipedia_no_results)) }
    } else {
        items(results, key = { it.path }) { article -> ArticleButton(article.title) { onOpen(article.path) } }
    }
}

// The start lists the topics, so that what the Wikipedia has is seen without guessing a title.
internal fun LazyListScope.start(
    archive: ArchiveState.Ready,
    state: WikipediaState,
    viewModel: WikipediaViewModel,
    onOpenPackages: () -> Unit,
) {
    item { StartingPoint(archive, viewModel::open) }
    item { ShelfChoice(state.shelf, state.reading, viewModel::read) }
    val index = archive.index
    if (index.topics.isNotEmpty()) {
        item { Heading(stringResource(R.string.wikipedia_topics)) }
        itemsIndexed(index.topics) { position, topic ->
            IndexButton(stringResource(R.string.wikipedia_topic, topic.name, topic.articles.size)) {
                viewModel.showIndexPage(IndexPage.Topic(position))
            }
        }
        item {
            IndexButton(stringResource(R.string.wikipedia_all_articles, index.allArticles.size)) {
                viewModel.showIndexPage(IndexPage.AllArticles)
            }
        }
    }
    // The optional packages of Kiwix, for whoever wants more than the essential Wikipedia (decision 0022).
    item { IndexButton(stringResource(R.string.wikipedia_open_packages), onOpenPackages) }
}

internal fun LazyListScope.indexPage(
    index: ArticleIndex,
    page: IndexPage,
    viewModel: WikipediaViewModel,
) {
    val topic = (page as? IndexPage.Topic)?.let { index.topics.getOrNull(it.position) }
    val articles = topic?.articles ?: index.allArticles
    item {
        OutlinedButton(
            onClick = viewModel::closeIndexPage,
            modifier = Modifier.heightIn(min = TouchTargets.minimum),
        ) { Text(stringResource(R.string.wikipedia_back_to_topics)) }
    }
    item { Heading(topic?.name ?: stringResource(R.string.wikipedia_all_articles_title)) }
    items(articles, key = { it.path }) { article -> ArticleButton(article.title) { viewModel.open(article.path) } }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(top = Spacing.medium).semantics { heading() },
    )
}

@Composable
private fun IndexButton(
    label: String,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TouchTargets.minimum),
    ) { Text(label, modifier = Modifier.fillMaxWidth()) }
}

@Composable
private fun StartingPoint(
    archive: ArchiveState.Ready,
    onOpen: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        Heading(nameOf(archive.kind))
        Text(
            stringResource(
                if (archive.kind ==
                    WikipediaKind.Essential
                ) {
                    R.string.wikipedia_explanation
                } else {
                    R.string.wikipedia_package_explanation
                },
            ),
        )
        archive.generatedOn?.let(::spanishLongDateOf)?.let { date ->
            Text(stringResource(R.string.wikipedia_generated_on, date))
        }
        // The main page Kiwix makes for its packages needs JavaScript, which the view keeps off: they are searched by
        // title (decision of the owner, 2026-12-03).
        archive.mainPage?.takeIf { archive.kind == WikipediaKind.Essential }?.let { main ->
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
