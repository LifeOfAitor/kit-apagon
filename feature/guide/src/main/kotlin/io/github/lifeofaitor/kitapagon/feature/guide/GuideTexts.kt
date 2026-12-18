package io.github.lifeofaitor.kitapagon.feature.guide

import android.content.res.AssetManager
import io.github.lifeofaitor.kitapagon.core.documents.Guide
import io.github.lifeofaitor.kitapagon.core.documents.GuideTopic
import io.github.lifeofaitor.kitapagon.core.documents.GuideTopics
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage

/**
 * The texts that the build copies into the app, in the [language] of the screen: the guide from docs/guia, topics in
 * the order of their numbers, and the battery tips from docs/consejos. The sources of the guide are the same in every
 * language (decision 0029).
 */
class GuideTexts(
    private val assets: AssetManager,
    private val language: AppLanguage,
) {
    fun guide(): Guide {
        val directory = directoryOf(GUIDE)
        val topicFiles =
            assets
                .list(directory)
                .orEmpty()
                .filter { TOPIC_FILE.matches(it) }
                .sorted()
        return Guide.of(topicFiles.map { read("$directory/$it") }, read("$GUIDE/$SOURCES_FILE"))
    }

    fun batteryTips(): GuideTopic = GuideTopics.tipsOf(read("${directoryOf(TIPS)}/$BATTERY_TIPS_FILE"))

    // Spanish, the language of the originals, is at the top, and each translation in the folder of its language.
    private fun directoryOf(texts: String): String =
        if (language == AppLanguage.SPANISH) texts else "$texts/${language.tag}"

    private fun read(path: String): String = assets.open(path).bufferedReader().use { it.readText() }

    private companion object {
        const val GUIDE = "guia"
        const val TIPS = "consejos"
        const val SOURCES_FILE = "fuentes.json"
        val TOPIC_FILE = Regex("""\d{2}-[a-z0-9-]+\.md""")
        const val BATTERY_TIPS_FILE = "bateria.md"
    }
}
