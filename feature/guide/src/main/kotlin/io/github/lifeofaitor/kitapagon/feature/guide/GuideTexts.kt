package io.github.lifeofaitor.kitapagon.feature.guide

import android.content.res.AssetManager
import io.github.lifeofaitor.kitapagon.core.documents.Guide

/** The guide that the build copies into the app from docs/guia, topics in the order of their numbers. */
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

    private fun read(path: String): String = assets.open(path).bufferedReader().use { it.readText() }

    private companion object {
        const val DIRECTORY = "guia"
        const val SOURCES_FILE = "fuentes.json"
        val TOPIC_FILE = Regex("""\d{2}-[a-z0-9-]+\.md""")
    }
}
