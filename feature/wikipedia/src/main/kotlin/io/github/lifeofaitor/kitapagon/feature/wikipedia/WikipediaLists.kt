package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.lifeofaitor.kitapagon.core.ui.component.NavigationRow
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishLongDateOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets
import io.github.lifeofaitor.kitapagon.core.ui.R as CoreUiR

// The lists of the screen: the results of a search, and the index by topic and from A to Z.

internal fun LazyListScope.results(
    results: List<ArticleTitle>,
    onOpen: (String) -> Unit,
) {
    if (results.isEmpty()) {
        item { Text(stringResource(R.string.wikipedia_no_results)) }
    } else {
        items(results, key = { it.path }) { article -> ArticleRow(article.title) { onOpen(article.path) } }
    }
}

// The start lists the topics, so that what the Wikipedia has is seen without guessing a title.
internal fun LazyListScope.start(
    archive: ArchiveState.Ready,
    viewModel: WikipediaViewModel,
) {
    item { StartingPoint(archive, viewModel::open) }
    val index = archive.index
    if (index.topics.isNotEmpty()) {
        item { Heading(stringResource(R.string.wikipedia_topics)) }
        itemsIndexed(index.topics) { position, topic ->
            IndexRow(topic.name, topic.articles.size) { viewModel.showIndexPage(IndexPage.Topic(position)) }
        }
        item {
            IndexRow(stringResource(R.string.wikipedia_all_articles_title), index.allArticles.size) {
                viewModel.showIndexPage(IndexPage.AllArticles)
            }
        }
    }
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
    items(articles, key = { it.path }) { article -> ArticleRow(article.title) { viewModel.open(article.path) } }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(top = Spacing.medium).semantics { heading() },
    )
}

// A topic of the index and how many articles it has: a line that leads to their list.
@Composable
private fun IndexRow(
    name: String,
    articleCount: Int,
    onClick: () -> Unit,
) {
    NavigationRow(
        title = name,
        summary = pluralStringResource(R.plurals.wikipedia_article_count, articleCount, articleCount),
        onClick = onClick,
    )
}

@Composable
private fun StartingPoint(
    archive: ArchiveState.Ready,
    onOpen: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        Heading(stringResource(R.string.wikipedia_title))
        Text(stringResource(R.string.wikipedia_explanation))
        archive.generatedOn?.let(::spanishLongDateOf)?.let { date ->
            Text(stringResource(R.string.wikipedia_generated_on, date))
        }
        archive.mainPage?.let { main ->
            NavigationRow(
                title = stringResource(R.string.wikipedia_open_main_page, main.title),
                icon = CoreUiR.drawable.icon_menu_book,
                onClick = { onOpen(main.path) },
            )
        }
    }
}

@Composable
private fun ArticleRow(
    title: String,
    onClick: () -> Unit,
) {
    NavigationRow(title = title, onClick = onClick)
}
