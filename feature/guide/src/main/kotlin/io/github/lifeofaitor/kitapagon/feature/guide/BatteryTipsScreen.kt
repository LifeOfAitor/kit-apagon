package io.github.lifeofaitor.kitapagon.feature.guide

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.ui.component.DocumentList
import io.github.lifeofaitor.kitapagon.core.ui.component.EmergencyNumberReminder
import io.github.lifeofaitor.kitapagon.core.ui.component.Loaded
import io.github.lifeofaitor.kitapagon.core.ui.component.Notice
import io.github.lifeofaitor.kitapagon.core.ui.component.NoticeKind
import io.github.lifeofaitor.kitapagon.core.ui.component.SectionTitle
import io.github.lifeofaitor.kitapagon.core.ui.component.loadedItems
import io.github.lifeofaitor.kitapagon.core.ui.component.rememberLoaded
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

/**
 * Common-sense tips to make the battery of the phone last. They look like a topic of the guide but stay apart from
 * it, with a notice, because no official source gives them (decision 0026).
 */
@Composable
fun BatteryTipsScreen(
    texts: GuideTexts,
    modifier: Modifier = Modifier,
) {
    val tips by rememberLoaded(texts::batteryTips)
    Surface(modifier = modifier.fillMaxSize()) {
        DocumentList(tips) {
            item {
                SectionTitle((tips as? Loaded.Ready)?.value?.title ?: stringResource(R.string.battery_tips_title))
            }
            item { EmergencyNumberReminder(Modifier.padding(vertical = Spacing.medium)) }
            // Amber, like the notice of the Wikipedia: the red stays for the 112.
            item { Notice(stringResource(R.string.battery_tips_not_official), NoticeKind.WARNING) }
            loadedItems(tips) { topic -> topicLines(topic) }
        }
    }
}
