package io.github.lifeofaitor.kitapagon.core.packageformat

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The Wikipedia of the app in the signed list (decision 0022): the essential one, which the app also carries
 * inside, and the optional packages of Kiwix. The list may have neither, and older apps ignore it entirely.
 */
data class WikipediaIndex(
    val essential: EssentialWikipedia?,
    val collections: List<KiwixCollection>,
)

/** The essential Wikipedia: a ZIM file published with the index and downloaded with the addresses of the details. */
data class EssentialWikipedia(
    val file: PublishedFile,
    /** The day it was generated, such as 2026-12-02; older than the data when a month could not generate it. */
    val generatedOn: String,
    val articleCount: Int,
)

enum class KiwixFlavour(
    val wireName: String,
) {
    /** Whole articles without pictures, the default. */
    NOPIC("nopic"),

    /** Whole articles with pictures. */
    MAXI("maxi"),

    /** Only the introduction of each article. */
    MINI("mini"),
    ;

    companion object {
        fun ofWireName(name: String): KiwixFlavour? = entries.firstOrNull { it.wireName == name }
    }
}

/** A file somewhere else than the data repository, checked with its hash after downloading it. */
data class RemoteFile(
    val url: String,
    val sizeBytes: Long,
    val sha256: String,
)

/** An optional package of Kiwix: one collection, such as Medicina, in one flavour. */
data class KiwixCollection(
    /** The name Kiwix gives the collection, such as "medicine", or "all" for the whole Wikipedia. */
    val topic: String,
    /** The name the app shows, such as "Medicina". */
    val title: String,
    val flavour: KiwixFlavour,
    /** The month Kiwix made it, such as 2026-10. */
    val period: String,
    val file: RemoteFile,
)

/** Reads and writes the `wikipedia` part of municipios.json. A damaged part never invalidates the list. */
object WikipediaIndexJson {
    const val KEY = "wikipedia"
    private const val ESSENTIAL = "essential"
    private const val COLLECTIONS = "collections"
    private const val GENERATED_ON = "generated_on"
    private const val ARTICLES = "articles"
    private const val TOPIC = "topic"
    private const val TITLE = "title"
    private const val FLAVOUR = "flavour"
    private const val PERIOD = "period"
    private const val URL = "url"
    private const val HTTPS_PREFIX = "https://"
    private val DATE = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    private val MONTH = Regex("^[0-9]{4}-[0-9]{2}$")
    private val TOPIC_FORMAT = Regex("^[a-z0-9-]{1,40}$")

    fun parseOrNull(element: JsonElement?): WikipediaIndex? {
        val wikipedia = element as? JsonObject ?: return null
        val essential = (wikipedia[ESSENTIAL] as? JsonObject)?.let(::essentialOf)
        val collections =
            (wikipedia[COLLECTIONS] as? JsonArray).orEmpty().mapNotNull {
                (it as? JsonObject)?.let(::collectionOf)
            }
        return WikipediaIndex(essential, collections)
    }

    fun write(index: WikipediaIndex): JsonObject =
        buildJsonObject {
            index.essential?.let { put(ESSENTIAL, essentialJson(it)) }
            put(COLLECTIONS, buildJsonArray { index.collections.forEach { add(collectionJson(it)) } })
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

    private fun collectionOf(collection: JsonObject): KiwixCollection? {
        val topic = collection.stringOrNull(TOPIC)?.takeIf(TOPIC_FORMAT::matches)
        val title = collection.nonBlankStringOrNull(TITLE)
        val flavour = collection.stringOrNull(FLAVOUR)?.let(KiwixFlavour::ofWireName)
        val period = collection.stringOrNull(PERIOD)?.takeIf(MONTH::matches)
        val named = if (topic != null && title != null) topic to title else null
        val dated = if (flavour != null && period != null) flavour to period else null
        val file = remoteFileOf(collection)
        return if (named != null && dated != null && file != null) {
            KiwixCollection(named.first, named.second, dated.first, dated.second, file)
        } else {
            null
        }
    }

    // Only encrypted connections, as for every other address of the index.
    private fun remoteFileOf(collection: JsonObject): RemoteFile? {
        val url = collection.stringOrNull(URL)?.takeIf { it.startsWith(HTTPS_PREFIX) }
        val size = collection.longOrNull(IndexJson.SIZE)?.takeIf { it > 0 }
        val sha256 = collection.stringOrNull(IndexJson.SHA256)?.takeIf(IndexJson::isSha256)
        return if (url != null && size != null && sha256 != null) RemoteFile(url, size, sha256) else null
    }

    private fun essentialJson(essential: EssentialWikipedia): JsonObject =
        buildJsonObject {
            put(IndexJson.NAME, essential.file.name)
            put(IndexJson.SIZE, essential.file.sizeBytes)
            put(IndexJson.SHA256, essential.file.sha256)
            put(GENERATED_ON, essential.generatedOn)
            put(ARTICLES, essential.articleCount)
        }

    private fun collectionJson(collection: KiwixCollection): JsonObject =
        buildJsonObject {
            put(TOPIC, collection.topic)
            put(TITLE, collection.title)
            put(FLAVOUR, collection.flavour.wireName)
            put(PERIOD, collection.period)
            put(URL, collection.file.url)
            put(IndexJson.SIZE, collection.file.sizeBytes)
            put(IndexJson.SHA256, collection.file.sha256)
        }
}
