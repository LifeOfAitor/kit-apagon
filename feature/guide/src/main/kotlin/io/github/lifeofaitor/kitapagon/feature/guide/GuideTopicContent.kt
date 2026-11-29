package io.github.lifeofaitor.kitapagon.feature.guide

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.lifeofaitor.kitapagon.core.documents.Guide
import io.github.lifeofaitor.kitapagon.core.documents.GuideSource
import io.github.lifeofaitor.kitapagon.core.documents.GuideTopic
import io.github.lifeofaitor.kitapagon.core.documents.SourceDateMeaning
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishLongDateOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

/** The lines of a topic and, after them, its sources with the attribution each organization asks for. */
internal fun LazyListScope.topicContent(
    guide: Guide,
    topic: GuideTopic,
) {
    topic.sections.forEach { section ->
        section.heading?.let { heading -> item { Subheading(heading) } }
        items(section.lines) { line ->
            Text("• ${line.text}", modifier = Modifier.padding(start = Spacing.small, top = Spacing.small))
        }
    }
    item { Subheading(stringResource(R.string.guide_sources)) }
    item { Text(stringResource(R.string.guide_sources_explanation)) }
    items(guide.sourcesOf(topic), key = { it.id }) { SourceText(it) }
    item { ReviewDate(guide.sources.reviewed) }
}

@Composable
internal fun ReviewDate(isoDate: String) {
    Text(
        stringResource(R.string.guide_reviewed, spanishLongDateOf(isoDate) ?: isoDate),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = Spacing.medium),
    )
}

@Composable
private fun Subheading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() }.padding(top = Spacing.medium),
    )
}

@Composable
private fun SourceText(source: GuideSource) {
    Column(modifier = Modifier.padding(top = Spacing.small)) {
        Text(source.organization, style = MaterialTheme.typography.titleSmall)
        Text(source.title, style = MaterialTheme.typography.bodyMedium)
        Text(
            stringResource(source.dateMeaning.label(), spanishLongDateOf(source.date) ?: source.date),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(source.address, style = MaterialTheme.typography.bodySmall)
        source.notice?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}

@StringRes
private fun SourceDateMeaning.label(): Int =
    when (this) {
        SourceDateMeaning.PUBLISHED -> R.string.guide_source_published
        SourceDateMeaning.UPDATED -> R.string.guide_source_updated
        SourceDateMeaning.REVIEWED_BY_SOURCE -> R.string.guide_source_reviewed
        SourceDateMeaning.CONSULTED -> R.string.guide_source_consulted
    }
