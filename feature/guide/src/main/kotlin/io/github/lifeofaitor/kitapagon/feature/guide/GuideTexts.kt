package io.github.lifeofaitor.kitapagon.feature.guide

import android.content.res.AssetManager
import io.github.lifeofaitor.kitapagon.core.documents.Guide
import io.github.lifeofaitor.kitapagon.core.documents.GuideTopic
import io.github.lifeofaitor.kitapagon.core.documents.GuideTopics

/**
 * The texts that the build copies into the app: the guide from docs/guia, topics in the order of their numbers, and
 * the battery tips from docs/consejos.
 */
class GuideTexts(
    private val assets: AssetManager,
) {
    fun guide(): Guide {
        val topicFiles =
            assets
                .list(DIRECTORY)
                .orEmpty()
                .filter { TOPIC_FILE.matches(it) }
                .sorted()
        return Guide.of(topicFiles.map { read("$DIRECTORY/$it") }, read("$DIRECTORY/$SOURCES_FILE"))
    }

    fun batteryTips(): GuideTopic = GuideTopics.tipsOf(read(BATTERY_TIPS_FILE))

    private fun read(path: String): String = assets.open(path).bufferedReader().use { it.readText() }

    private companion object {
        const val DIRECTORY = "guia"
        const val SOURCES_FILE = "fuentes.json"
        val TOPIC_FILE = Regex("""\d{2}-[a-z0-9-]+\.md""")
        const val BATTERY_TIPS_FILE = "consejos/bateria.md"
    }
}
