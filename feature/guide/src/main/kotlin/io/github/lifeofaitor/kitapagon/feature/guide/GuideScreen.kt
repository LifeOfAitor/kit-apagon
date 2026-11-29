package io.github.lifeofaitor.kitapagon.feature.guide

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.documents.Guide
import io.github.lifeofaitor.kitapagon.core.ui.component.DocumentList
import io.github.lifeofaitor.kitapagon.core.ui.component.EmergencyNumberNotice
import io.github.lifeofaitor.kitapagon.core.ui.component.Loaded
import io.github.lifeofaitor.kitapagon.core.ui.component.SectionTitle
import io.github.lifeofaitor.kitapagon.core.ui.component.loadedItems
import io.github.lifeofaitor.kitapagon.core.ui.component.rememberLoaded
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/**
 * The offline guide: the list of topics and, one touch away, each topic with the sources of its lines
 * (decision 0019). The 112 notice stays at the top, even if the guide could not be read. Back returns
 * from a topic to the list, and from the list to the previous screen.
 */
@Composable
fun GuideScreen(
    texts: GuideTexts,
    isDialerUnavailable: Boolean,
    onCallEmergencyNumber: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val guide by rememberLoaded(texts::guide)
    var openTopicIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    BackHandler(enabled = openTopicIndex != null) { openTopicIndex = null }
    val openTopic = openTopicIndex?.let { index -> (guide as? Loaded.Ready)?.value?.topics?.getOrNull(index) }
    Surface(modifier = modifier.fillMaxSize()) {
        // A topic opens at its beginning, not where the list was scrolled to.
        key(openTopicIndex) {
            DocumentList {
                item { SectionTitle(openTopic?.title ?: stringResource(R.string.guide_title)) }
                item {
                    EmergencyNumberNotice(
                        onCallEmergencyNumber = onCallEmergencyNumber,
                        modifier = Modifier.padding(vertical = Spacing.medium),
                        isDialerUnavailable = isDialerUnavailable,
                    )
                }
                loadedItems(guide) { loaded ->
                    when (openTopic) {
                        null -> topicList(loaded) { openTopicIndex = it }
                        else -> topicContent(loaded, openTopic)
                    }
                }
            }
        }
    }
}

private fun LazyListScope.topicList(
    guide: Guide,
    onOpen: (Int) -> Unit,
) {
    item { Text(stringResource(R.string.guide_explanation)) }
    itemsIndexed(guide.topics) { index, topic -> TopicButton(topic.title) { onOpen(index) } }
    item { Text(stringResource(R.string.guide_not_covered), modifier = Modifier.padding(top = Spacing.medium)) }
    item { ReviewDate(guide.sources.reviewed) }
}

@Composable
private fun TopicButton(
    title: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum).padding(top = Spacing.small),
    ) { Text(title) }
}
