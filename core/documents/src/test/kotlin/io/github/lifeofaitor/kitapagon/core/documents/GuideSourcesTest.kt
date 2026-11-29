package io.github.lifeofaitor.kitapagon.core.documents

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GuideSourcesTest {
    @Test
    fun readsEverySourceWithItsDateAndItsNotice() {
        val sources = GuideSources.of(sourcesJson(source("a", notice = "Origen de los datos: A."), source("b")))

        assertEquals("2026-11-29", sources.reviewed)
        assertEquals(
            GuideSource(
                id = "a",
                organization = "Organismo a",
                title = "Título a",
                address = "https://example.org/a",
                date = "2025-04-29",
                dateMeaning = SourceDateMeaning.PUBLISHED,
                notice = "Origen de los datos: A.",
            ),
            sources.withId("a"),
        )
        assertEquals(null, sources.withId("b").notice)
    }

    @Test
    fun readsEveryMeaningOfTheDate() {
        val meanings = listOf("published", "updated", "reviewedBySource", "consulted")
        val sources = GuideSources.of(sourcesJson(*meanings.map { source(it, dateMeaning = it) }.toTypedArray()))

        assertEquals(SourceDateMeaning.entries, sources.sources.map { it.dateMeaning })
    }

    @Test
    fun rejectsAnUnknownSourceAnUnknownMeaningAndAWrongDate() {
        assertFailsWith<IllegalArgumentException> { GuideSources.of(sourcesJson(source("a"))).withId("b") }
        assertFailsWith<IllegalArgumentException> { GuideSources.of(sourcesJson(source("a", dateMeaning = "seen"))) }
        assertFailsWith<IllegalArgumentException> { GuideSources.of(sourcesJson(source("a", date = "29/04/2025"))) }
        assertFailsWith<IllegalArgumentException> { GuideSources.of(sourcesJson(reviewed = "ayer")) }
    }

    @Test
    fun rejectsTwoSourcesWithTheSameIdentifierAndMissingFields() {
        assertFailsWith<IllegalArgumentException> { GuideSources.of(sourcesJson(source("a"), source("a"))) }
        assertFailsWith<IllegalArgumentException> { GuideSources.of("""{"reviewed": "2026-11-29"}""") }
        assertFailsWith<IllegalArgumentException> {
            GuideSources.of("""{"reviewed": "2026-11-29", "sources": [{"id": "a"}]}""")
        }
        assertFailsWith<IllegalArgumentException> { GuideSources.of("no es JSON") }
    }

    private fun sourcesJson(
        vararg sources: String,
        reviewed: String = "2026-11-29",
    ) = """{"reviewed": "$reviewed", "sources": [${sources.joinToString(",")}]}"""

    private fun source(
        id: String,
        notice: String? = null,
        dateMeaning: String = "published",
        date: String = "2025-04-29",
    ): String {
        val noticeField = notice?.let { ""","notice": "$it"""" }.orEmpty()
        return """{"id": "$id", "organization": "Organismo $id", "title": "Título $id",
            "address": "https://example.org/$id", "date": "$date", "dateMeaning": "$dateMeaning"$noticeField}"""
    }
}
