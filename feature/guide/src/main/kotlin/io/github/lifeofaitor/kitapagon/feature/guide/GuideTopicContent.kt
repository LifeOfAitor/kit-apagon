package io.github.lifeofaitor.kitapagon.feature.guide

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.lifeofaitor.kitapagon.core.documents.Guide
import io.github.lifeofaitor.kitapagon.core.documents.GuideSource
import io.github.lifeofaitor.kitapagon.core.documents.GuideTopic
import io.github.lifeofaitor.kitapagon.core.documents.SourceDateMeaning
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishLongDateOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/**
 * The lines of a topic and, after them, its sources with the attribution each organization asks for. The sources are
 * folded under a button that says how many there are, so the advice is what the eye meets first.
 */
internal fun LazyListScope.topicContent(
    guide: Guide,
    topic: GuideTopic,
    sourcesShown: Boolean,
    onToggleSources: () -> Unit,
) {
    topicLines(topic)
    val sources = guide.sourcesOf(topic)
    item { SourcesToggle(sources.size, sourcesShown, onToggleSources) }
    if (sourcesShown) {
        item { Text(stringResource(R.string.guide_sources_explanation)) }
        items(sources, key = { it.id }) { SourceText(it) }
    }
    item { ReviewDate(guide.sources.reviewed) }
}

/** The lines of a topic under their headings, also used for the battery tips. */
internal fun LazyListScope.topicLines(topic: GuideTopic) {
    topic.sections.forEach { section ->
        section.heading?.let { heading -> item { Subheading(heading) } }
        items(section.lines) { line -> AdviceLine(line.text) }
    }
}

// A mark in the colour of the app instead of a typed bullet, and room between lines, so each piece of advice reads
// on its own.
@Composable
private fun AdviceLine(text: String) {
    Row(
        modifier = Modifier.padding(top = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Box(
            modifier =
                Modifier
                    .padding(top = MARK_OFFSET)
                    .size(MARK_SIZE)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
        )
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SourcesToggle(
    count: Int,
    shown: Boolean,
    onToggle: () -> Unit,
) {
    OutlinedButton(
        onClick = onToggle,
        modifier = Modifier.padding(top = Spacing.large).heightIn(min = TouchTargets.minimum),
    ) {
        Text(
            pluralStringResource(
                if (shown) R.plurals.guide_hide_sources else R.plurals.guide_show_sources,
                count,
                count,
            ),
        )
    }
}

private val MARK_SIZE = 8.dp
private val MARK_OFFSET = 8.dp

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
