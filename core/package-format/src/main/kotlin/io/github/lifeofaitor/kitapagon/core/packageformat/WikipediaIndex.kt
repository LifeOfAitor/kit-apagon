package io.github.lifeofaitor.kitapagon.core.packageformat

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The Wikipedia of the app in the signed list (decisions 0022 and 0023): the essential one, which the app also
 * carries inside. The list may not have it, and older apps ignore it entirely. Lists published before decision
 * 0023 also name the optional packages of Kiwix; they are ignored.
 */
data class WikipediaIndex(
    val essential: EssentialWikipedia?,
)

/** The essential Wikipedia: a ZIM file published with the index and downloaded with the addresses of the details. */
data class EssentialWikipedia(
    val file: PublishedFile,
    /** The day it was generated, such as 2026-12-02; older than the data when a month could not generate it. */
    val generatedOn: String,
    val articleCount: Int,
)

/** Reads and writes the `wikipedia` part of municipios.json. A damaged part never invalidates the list. */
object WikipediaIndexJson {
    const val KEY = "wikipedia"
    private const val ESSENTIAL = "essential"
    private const val GENERATED_ON = "generated_on"
    private const val ARTICLES = "articles"
    private val DATE = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

    fun parseOrNull(element: JsonElement?): WikipediaIndex? {
        val wikipedia = element as? JsonObject ?: return null
        return WikipediaIndex((wikipedia[ESSENTIAL] as? JsonObject)?.let(::essentialOf))
    }

    fun write(index: WikipediaIndex): JsonObject =
        buildJsonObject {
            index.essential?.let { put(ESSENTIAL, essentialJson(it)) }
        }

    private fun essentialOf(essential: JsonObject): EssentialWikipedia? {
        val file = publishedFileOf(essential) ?: return null
        val generatedOn = essential.stringOrNull(GENERATED_ON)?.takeIf(DATE::matches)
        val articles = essential.longOrNull(ARTICLES)?.takeIf { it in 1..Int.MAX_VALUE }?.toInt()
        return if (generatedOn != null && articles != null) EssentialWikipedia(file, generatedOn, articles) else null
    }

    private fun publishedFileOf(file: JsonObject): PublishedFile? {
        val name = file.stringOrNull(IndexJson.NAME)?.takeIf(IndexJson::isPublishedName)
        val size = file.longOrNull(IndexJson.SIZE)?.takeIf { it > 0 }
        val sha256 = file.stringOrNull(IndexJson.SHA256)?.takeIf(IndexJson::isSha256)
        return if (name != null && size != null && sha256 != null) PublishedFile(name, size, sha256) else null
    }

    private fun essentialJson(essential: EssentialWikipedia): JsonObject =
        buildJsonObject {
            put(IndexJson.NAME, essential.file.name)
            put(IndexJson.SIZE, essential.file.sizeBytes)
            put(IndexJson.SHA256, essential.file.sha256)
            put(GENERATED_ON, essential.generatedOn)
            put(ARTICLES, essential.articleCount)
        }
}
