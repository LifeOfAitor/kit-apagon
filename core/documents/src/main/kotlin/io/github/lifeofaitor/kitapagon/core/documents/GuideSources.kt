package io.github.lifeofaitor.kitapagon.core.documents

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * What the date of a source means. The reuse conditions ask to cite the date of the last update, and
 * when a page shows none the app gives the day it was consulted (decision 0019).
 */
enum class SourceDateMeaning(
    internal val writtenAs: String,
) {
    PUBLISHED("published"),
    UPDATED("updated"),
    REVIEWED_BY_SOURCE("reviewedBySource"),
    CONSULTED("consulted"),
}

/** An official source of the guide, as the app cites it. */
data class GuideSource(
    val id: String,
    val organization: String,
    val title: String,
    val address: String,
    /** ISO date, such as 2025-04-29, whose meaning is [dateMeaning]. */
    val date: String,
    val dateMeaning: SourceDateMeaning,
    /** The attribution the organization asks to show, when it asks for one. */
    val notice: String?,
)

/** The sources of the guide and the day its texts were last compared with them. */
data class GuideSources(
    /** ISO date of the last review of the texts. */
    val reviewed: String,
    val sources: List<GuideSource>,
) {
    init {
        requireIsoDate(reviewed)
        sources.forEach { requireIsoDate(it.date) }
        require(sources.map { it.id }.toSet().size == sources.size) { "Two sources share an identifier." }
    }

    fun withId(id: String): GuideSource =
        sources.firstOrNull { it.id == id } ?: throw IllegalArgumentException("Unknown source: $id")

    companion object {
        /** Reads `fuentes.json`, which is part of the app, so a malformed one throws IllegalArgumentException. */
        fun of(json: String): GuideSources {
            val root = Json.parseToJsonElement(json).jsonObject
            return GuideSources(
                reviewed = root.string("reviewed"),
                sources = root.required("sources").jsonArray.map { sourceOf(it.jsonObject) },
            )
        }

        private fun sourceOf(source: JsonObject): GuideSource {
            val meaning = source.string("dateMeaning")
            return GuideSource(
                id = source.string("id"),
                organization = source.string("organization"),
                title = source.string("title"),
                address = source.string("address"),
                date = source.string("date"),
                dateMeaning =
                    SourceDateMeaning.entries.firstOrNull { it.writtenAs == meaning }
                        ?: throw IllegalArgumentException("Unknown date meaning: $meaning"),
                notice = source.optionalString("notice"),
            )
        }

        private fun JsonObject.required(key: String) = get(key) ?: throw IllegalArgumentException("Missing $key")

        private fun JsonObject.string(key: String): String =
            optionalString(key) ?: throw IllegalArgumentException("Missing $key in $this")

        private fun JsonObject.optionalString(key: String): String? =
            (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content

        private fun requireIsoDate(date: String) {
            try {
                LocalDate.parse(date)
            } catch (expectedOnlyForAMistypedDate: DateTimeParseException) {
                throw IllegalArgumentException("Not an ISO date: $date", expectedOnlyForAMistypedDate)
            }
        }
    }
}
