package io.github.lifeofaitor.kitapagon.core.packageformat

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class WikipediaIndexTest {
    private val hash = "a".repeat(64)
    private val essential =
        EssentialWikipedia(PublishedFile("wikipedia-esencial-2026-12-02.zim", 4_256_998, hash), "2026-12-02", 199)
    private val wikipedia = WikipediaIndex(essential)

    private fun parsed(list: MunicipalityList): MunicipalityList =
        assertIs<MunicipalityListResult.Valid>(MunicipalityListParser.parse(MunicipalityListWriter.write(list))).list

    @Test
    fun theWikipediaOfTheListReadsBackExactlyAsItWasWritten() {
        val list = municipalityList().copy(wikipedia = wikipedia)

        assertEquals(wikipedia, parsed(list).wikipedia)
    }

    @Test
    fun aListWithoutWikipediaStillReadsAsBefore() {
        val list = municipalityList()

        assertEquals(list, parsed(list))
        assertNull(parsed(list).wikipedia)
    }

    @Test
    fun aDamagedWikipediaNeverInvalidatesTheListOfMunicipalities() {
        val written = MunicipalityListWriter.write(municipalityList())
        val damaged = written.removeSuffix("}") + ",\"wikipedia\":\"not an object\"}"

        val list = assertIs<MunicipalityListResult.Valid>(MunicipalityListParser.parse(damaged)).list

        assertNull(list.wikipedia)
        assertEquals(municipalityList().municipalities, list.municipalities)
    }

    @Test
    fun aDamagedEssentialIsLeftOut() {
        val json =
            WikipediaIndexJson
                .write(wikipedia)
                .toString()
                .replace("\"generated_on\":\"2026-12-02\"", "\"generated_on\":\"diciembre\"")

        assertEquals(WikipediaIndex(null), WikipediaIndexJson.parseOrNull(Json.parseToJsonElement(json)))
    }

    @Test
    fun anEssentialWithoutArticlesIsNotAnEssential() {
        val json = WikipediaIndexJson.write(wikipedia).toString().replace("\"articles\":199", "\"articles\":0")

        assertNull(WikipediaIndexJson.parseOrNull(Json.parseToJsonElement(json))?.essential)
    }

    // The lists published before decision 0023 also name the optional packages of Kiwix.
    @Test
    fun theOptionalPackagesOfOlderListsAreIgnored() {
        val older =
            WikipediaIndexJson.write(wikipedia).toString().removeSuffix("}") +
                ",\"collections\":[{\"topic\":\"medicine\",\"title\":\"Medicina\"}]}"

        assertEquals(wikipedia, WikipediaIndexJson.parseOrNull(Json.parseToJsonElement(older)))
    }

    @Test
    fun theListNoLongerWritesOptionalPackages() {
        assertEquals(setOf("essential"), WikipediaIndexJson.write(wikipedia).keys)
    }
}
