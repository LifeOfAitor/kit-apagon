package io.github.lifeofaitor.kitapagon.core.packagedownload

import io.github.lifeofaitor.kitapagon.core.packageformat.EssentialWikipedia
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityList
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndex
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndexJson
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The essential Wikipedia of a signed list, ready to download. It is published next to the details of the
 * provinces, so it has their addresses: one for each mirror (decision 0022).
 */
data class DownloadableEssential(
    val essential: EssentialWikipedia,
    val urls: List<String>,
) {
    val source: DownloadSource get() = DownloadSource(urls, 0, essential.file.sizeBytes, essential.file.sha256)

    companion object {
        private const val ZIM_SUFFIX = ".zim"

        /** Null when the list has no essential Wikipedia, or one that is not a ZIM file. */
        fun of(list: MunicipalityList): DownloadableEssential? =
            list.wikipedia
                ?.essential
                ?.takeIf { it.file.name.endsWith(ZIM_SUFFIX) }
                ?.let { DownloadableEssential(it, list.addresses.detailsAddressesOf(list.dataVersion, it.file.name)) }
    }
}

/** The essential Wikipedia as the background download keeps it until it finishes, even if the app is closed. */
object DownloadableEssentialJson {
    private const val WIKIPEDIA = "wikipedia"
    private const val URLS = "urls"

    fun write(target: DownloadableEssential): String =
        buildJsonObject {
            put(WIKIPEDIA, WikipediaIndexJson.write(WikipediaIndex(target.essential, emptyList())))
            put(URLS, buildJsonArray { target.urls.forEach { add(JsonPrimitive(it)) } })
        }.toString()

    /** Null for anything this object did not write. */
    fun parseOrNull(text: String): DownloadableEssential? =
        try {
            val root = Json.parseToJsonElement(text) as? JsonObject
            val essential = WikipediaIndexJson.parseOrNull(root?.get(WIKIPEDIA))?.essential
            val urls = (root?.get(URLS) as? JsonArray)?.let(::urlsOf)
            if (essential != null && !urls.isNullOrEmpty()) DownloadableEssential(essential, urls) else null
        } catch (expectedForTextThisObjectDidNotWrite: SerializationException) {
            null
        }

    // Null if any of them is not text.
    private fun urlsOf(array: JsonArray): List<String>? =
        array
            .map { element -> (element as? JsonPrimitive)?.takeIf(JsonPrimitive::isString)?.content }
            .takeIf { urls -> urls.none { it == null } }
            ?.filterNotNull()
}
